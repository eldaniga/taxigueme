/**
 * Criterio de asignación de Taxígueme (característica 4), en JavaScript puro.
 *
 * Es la misma regla que SelectorTaxis.java de la app, para que lo que ve el
 * pasajero ("el taxi más cercano") coincida con lo que decide el servidor:
 *   1. Solo taxis LIBRES, con posición y conectados hace menos de 3 minutos.
 *   2. Se descartan los que ya rechazaron (o dejaron caducar) este viaje.
 *   3. Se ordenan por distancia al punto de recogida, en tramos de 50 m.
 *   4. Empate: primero el que lleva más tiempo libre esperando (libreDesde).
 *
 * No depende de Firebase: se puede probar con `npm test`.
 */
"use strict";

const RADIO_TIERRA_M = 6371008.8;
const MARGEN_EMPATE_M = 50;
const ANTIGUEDAD_MAX_MS = 3 * 60 * 1000;

/** Distancia en línea recta (haversine) en metros entre dos {lat, lng}. */
function distanciaMetros(a, b) {
  const rad = (g) => (g * Math.PI) / 180;
  const dLat = rad(b.lat - a.lat);
  const dLng = rad(b.lng - a.lng);
  const h = Math.sin(dLat / 2) ** 2 +
    Math.cos(rad(a.lat)) * Math.cos(rad(b.lat)) * Math.sin(dLng / 2) ** 2;
  return 2 * RADIO_TIERRA_M * Math.asin(Math.min(1, Math.sqrt(h)));
}

/** Convierte un Timestamp de Firestore, Date o número a milisegundos (o null). */
function aMs(valor) {
  if (valor == null) return null;
  if (typeof valor === "number") return valor;
  if (valor instanceof Date) return valor.getTime();
  if (typeof valor.toMillis === "function") return valor.toMillis();
  return null;
}

/**
 * @param {Array<object>} taxis  documentos de taxis: {uid, estado, ubicacion, libreDesde, actualizado}
 * @param {{lat:number,lng:number}} recogida
 * @param {Array<string>} descartados  uids que ya rechazaron este viaje
 * @param {number} ahoraMs
 * @param {number} radioMaxM  distancia máxima (0 = sin límite)
 * @return {Array<{uid:string, distancia:number, taxi:object}>} candidatos ordenados
 */
function ordenarCandidatos(taxis, recogida, descartados, ahoraMs, radioMaxM) {
  const excluidos = new Set(descartados || []);
  return (taxis || [])
    .filter((t) => t.estado === "LIBRE" && t.ubicacion && !excluidos.has(t.uid))
    .filter((t) => {
      const visto = aMs(t.actualizado);
      return visto == null || ahoraMs - visto <= ANTIGUEDAD_MAX_MS;
    })
    .map((t) => ({uid: t.uid, taxi: t, distancia: distanciaMetros(t.ubicacion, recogida)}))
    .filter((c) => !radioMaxM || c.distancia <= radioMaxM)
    .sort((a, b) => {
      const tramoA = Math.round(a.distancia / MARGEN_EMPATE_M);
      const tramoB = Math.round(b.distancia / MARGEN_EMPATE_M);
      if (tramoA !== tramoB) return tramoA - tramoB;
      const libreA = aMs(a.taxi.libreDesde);
      const libreB = aMs(b.taxi.libreDesde);
      if (libreA != null && libreB != null && libreA !== libreB) return libreA - libreB;
      return a.distancia - b.distancia;
    });
}

module.exports = {distanciaMetros, ordenarCandidatos, aMs, ANTIGUEDAD_MAX_MS};
