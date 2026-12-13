"use strict";
const test = require("node:test");
const assert = require("node:assert/strict");
const {distanciaMetros, ordenarCandidatos} = require("../asignacion");

const RECOGIDA = {lat: 38.0937, lng: -3.6363};
const AHORA = 1_000_000_000;

function taxi(uid, lat, lng, libreDesde = 0, extra = {}) {
  return {uid, estado: "LIBRE", ubicacion: {lat, lng}, libreDesde, actualizado: AHORA, ...extra};
}

test("un grado de latitud son unos 111 km", () => {
  const d = distanciaMetros({lat: 38, lng: -3.6}, {lat: 39, lng: -3.6});
  assert.ok(Math.abs(d - 111195) < 50);
});

test("elige el taxi más cercano", () => {
  const r = ordenarCandidatos([
    taxi("lejos", 38.11, -3.6363),
    taxi("cerca", 38.095, -3.6363),
    taxi("medio", 38.10, -3.6363),
  ], RECOGIDA, [], AHORA, 0);
  assert.deepEqual(r.map((c) => c.uid), ["cerca", "medio", "lejos"]);
});

test("empate: gana el que lleva más tiempo libre", () => {
  const r = ordenarCandidatos([
    taxi("nuevo", 38.095, -3.6363, 900),
    taxi("veterano", 38.095, -3.6362, 100),
  ], RECOGIDA, [], AHORA, 0);
  assert.equal(r[0].uid, "veterano");
});

test("descarta ocupados, rechazados, lejanos y desconectados", () => {
  const r = ordenarCandidatos([
    taxi("ocupado", 38.094, -3.6363, 0, {estado: "OCUPADO"}),
    taxi("rechazo", 38.0941, -3.6363),
    taxi("lejano", 38.2, -3.6363),
    taxi("desconectado", 38.0942, -3.6363, 0, {actualizado: AHORA - 10 * 60 * 1000}),
    taxi("valido", 38.096, -3.6363),
  ], RECOGIDA, ["rechazo"], AHORA, 5000);
  assert.deepEqual(r.map((c) => c.uid), ["valido"]);
});

test("sin taxis devuelve lista vacía", () => {
  assert.deepEqual(ordenarCandidatos([], RECOGIDA, [], AHORA, 0), []);
  assert.deepEqual(ordenarCandidatos(null, RECOGIDA, [], AHORA, 0), []);
});
