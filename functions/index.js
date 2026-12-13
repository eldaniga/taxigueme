/**
 * Cloud Functions de Taxígueme.
 *
 * Aquí vive la ASIGNACIÓN AUTOMÁTICA (característica 4). Se hace en el servidor,
 * y no en los móviles, para que la decisión sea única y ningún taxi pueda quedarse
 * dos viajes a la vez: las transacciones de Firestore garantizan que, si dos viajes
 * intentan quedarse el mismo taxi a la vez, solo uno lo consigue.
 *
 * Flujo:
 *   1. Un pasajero crea viajes/{id} en estado SOLICITADO  → alCrearViaje
 *   2. Se ofrece al taxi libre más cercano (taxistaOfrecidoId + ofertaExpira) y
 *      ese taxi pasa a OFRECIDO.
 *   3a. El taxista acepta (lo escribe el móvil)            → alActualizarViaje: taxi OCUPADO
 *   3b. Rechaza o no responde a tiempo                     → se pasa al siguiente taxi
 *   4. Si no queda ninguno, el viaje pasa a SIN_TAXIS.
 *   5. Al terminar o cancelar, el taxi vuelve a estar LIBRE.
 */
"use strict";

const {initializeApp} = require("firebase-admin/app");
const {getFirestore, FieldValue, Timestamp} = require("firebase-admin/firestore");
const {setGlobalOptions} = require("firebase-functions/v2");
const {onDocumentCreated, onDocumentUpdated} = require("firebase-functions/v2/firestore");
const {onSchedule} = require("firebase-functions/v2/scheduler");
const logger = require("firebase-functions/logger");
const {ordenarCandidatos} = require("./asignacion");

initializeApp();
const db = getFirestore();

// Misma región que la base de datos (Madrid): los disparadores de Firestore lo exigen.
setGlobalOptions({region: "europe-southwest1", maxInstances: 5});

/** Segundos que tiene el taxista para aceptar (igual que Constantes.SEGUNDOS_PARA_ACEPTAR). */
const SEGUNDOS_PARA_ACEPTAR = 20;
/** Solo se ofrecen viajes a taxis a menos de esta distancia del punto de recogida. */
const RADIO_ASIGNACION_M = 10000;
/** Intentos si el taxi elegido deja de estar libre justo antes de ofrecérselo. */
const MAX_INTENTOS = 5;
const ESTADOS_FINALES = ["FINALIZADO", "CANCELADO", "SIN_TAXIS"];

// ---------------------------------------------------------------------------
// Asignación
// ---------------------------------------------------------------------------

/**
 * Ofrece el viaje al mejor taxi libre que aún no lo haya rechazado.
 * @param {string} viajeId
 */
async function ofrecerAlSiguiente(viajeId) {
  const viajeRef = db.collection("viajes").doc(viajeId);

  for (let intento = 0; intento < MAX_INTENTOS; intento++) {
    const viaje = (await viajeRef.get()).data();
    if (!viaje || viaje.estado !== "SOLICITADO" || viaje.taxistaOfrecidoId) return;

    const libres = await db.collection("taxis").where("estado", "==", "LIBRE").get();
    const candidatos = ordenarCandidatos(
        libres.docs.map((d) => ({uid: d.id, ...d.data()})),
        viaje.origen, viaje.taxistasDescartados, Date.now(), RADIO_ASIGNACION_M);

    if (candidatos.length === 0) {
      await marcarSinTaxis(viajeRef);
      return;
    }

    const elegido = candidatos[0];
    const taxiRef = db.collection("taxis").doc(elegido.uid);
    // Transacción: el viaje sigue esperando Y el taxi sigue libre, o no se hace nada.
    const resultado = await db.runTransaction(async (tx) => {
      const [v, t] = await Promise.all([tx.get(viajeRef), tx.get(taxiRef)]);
      if (v.get("estado") !== "SOLICITADO" || v.get("taxistaOfrecidoId")) return "terminado";
      if (t.get("estado") !== "LIBRE") return "ocupado";
      tx.update(viajeRef, {
        taxistaOfrecidoId: elegido.uid,
        ofertaExpira: Timestamp.fromMillis(Date.now() + SEGUNDOS_PARA_ACEPTAR * 1000),
      });
      tx.update(taxiRef, {estado: "OFRECIDO", viajeActualId: viajeId});
      return "ofrecido";
    });

    if (resultado === "ofrecido") {
      logger.info(`Viaje ${viajeId} ofrecido a ${elegido.uid} (${Math.round(elegido.distancia)} m)`);
      return;
    }
    if (resultado === "terminado") return;
    // "ocupado": otro viaje se lo quedó entre la consulta y la transacción → siguiente
  }
  logger.warn(`Viaje ${viajeId}: no se pudo ofrecer tras ${MAX_INTENTOS} intentos`);
}

async function marcarSinTaxis(viajeRef) {
  await db.runTransaction(async (tx) => {
    const v = await tx.get(viajeRef);
    if (v.get("estado") !== "SOLICITADO" || v.get("taxistaOfrecidoId")) return;
    tx.update(viajeRef, {estado: "SIN_TAXIS", ofertaExpira: null});
  });
  logger.info(`Viaje ${viajeRef.id}: sin taxis disponibles`);
}

/**
 * Devuelve un taxi a LIBRE si estaba atendiendo/ofrecido para este viaje.
 * @param {string} uid
 * @param {string} viajeId
 * @param {boolean} reiniciarEspera  si true, libreDesde = ahora (acaba de terminar un viaje)
 */
async function liberarTaxi(uid, viajeId, reiniciarEspera) {
  if (!uid) return;
  const taxiRef = db.collection("taxis").doc(uid);
  await db.runTransaction(async (tx) => {
    const t = await tx.get(taxiRef);
    if (!t.exists || t.get("viajeActualId") !== viajeId) return;
    const cambios = {estado: "LIBRE", viajeActualId: FieldValue.delete()};
    if (reiniciarEspera) cambios.libreDesde = FieldValue.serverTimestamp();
    tx.update(taxiRef, cambios);
  });
}

// ---------------------------------------------------------------------------
// Disparadores
// ---------------------------------------------------------------------------

/** 1. Nueva solicitud → buscar taxi. */
exports.alCrearViaje = onDocumentCreated("viajes/{viajeId}", async (evento) => {
  const viaje = evento.data && evento.data.data();
  if (!viaje || viaje.estado !== "SOLICITADO") return;
  await ofrecerAlSiguiente(evento.params.viajeId);
});

/** 2. Cambios en un viaje → mantener coherente el estado de los taxis. */
exports.alActualizarViaje = onDocumentUpdated("viajes/{viajeId}", async (evento) => {
  const id = evento.params.viajeId;
  const antes = evento.data.before.data();
  const despues = evento.data.after.data();

  // Rechazo o caducidad: había oferta y ya no, y sigue sin taxi → siguiente candidato
  if (antes.taxistaOfrecidoId && !despues.taxistaOfrecidoId && despues.estado === "SOLICITADO") {
    await liberarTaxi(antes.taxistaOfrecidoId, id, false);
    await ofrecerAlSiguiente(id);
    return;
  }

  // Aceptado: el taxi queda OCUPADO con este viaje
  if (antes.estado === "SOLICITADO" && despues.estado === "ACEPTADO" && despues.taxistaId) {
    await db.collection("taxis").doc(despues.taxistaId)
        .update({estado: "OCUPADO", viajeActualId: id});
    return;
  }

  // Fin del viaje (finalizado, cancelado o sin taxis): liberar al taxi implicado
  if (!ESTADOS_FINALES.includes(antes.estado) && ESTADOS_FINALES.includes(despues.estado)) {
    const uid = despues.taxistaId || antes.taxistaOfrecidoId;
    await liberarTaxi(uid, id, despues.estado === "FINALIZADO");
    if (despues.taxistaOfrecidoId) {
      await evento.data.after.ref.update({taxistaOfrecidoId: null, ofertaExpira: null});
    }
  }
});

/**
 * 3. Cada minuto: ofertas caducadas (el taxista no respondió, p. ej. con la app
 * cerrada) y solicitudes que se quedaron sin procesar. La app del taxista ya
 * rechaza sola al agotarse la cuenta atrás; esto cubre el caso de que no pueda.
 */
exports.revisarOfertas = onSchedule("every 1 minutes", async () => {
  const ahora = Timestamp.now();

  const caducadas = await db.collection("viajes")
      .where("estado", "==", "SOLICITADO")
      .where("ofertaExpira", "<=", ahora)
      .get();
  for (const doc of caducadas.docs) {
    await db.runTransaction(async (tx) => {
      const v = await tx.get(doc.ref);
      const ofrecido = v.get("taxistaOfrecidoId");
      const expira = v.get("ofertaExpira");
      if (v.get("estado") !== "SOLICITADO" || !ofrecido || !expira ||
          expira.toMillis() > Date.now()) return;
      tx.update(doc.ref, {
        taxistaOfrecidoId: null,
        ofertaExpira: null,
        taxistasDescartados: FieldValue.arrayUnion(ofrecido),
      });
    });
    // El cambio dispara alActualizarViaje, que pasa al siguiente taxi.
  }

  const pendientes = await db.collection("viajes")
      .where("estado", "==", "SOLICITADO")
      .where("taxistaOfrecidoId", "==", null)
      .get();
  for (const doc of pendientes.docs) {
    await ofrecerAlSiguiente(doc.id);
  }
});
