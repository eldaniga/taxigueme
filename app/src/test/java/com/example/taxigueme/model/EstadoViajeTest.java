package com.example.taxigueme.model;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EstadoViajeTest {

    @Test
    public void flujoNormalCompleto() {
        assertTrue(EstadoViaje.SOLICITADO.puedePasarA(EstadoViaje.ACEPTADO));
        assertTrue(EstadoViaje.ACEPTADO.puedePasarA(EstadoViaje.EN_CURSO));
        assertTrue(EstadoViaje.EN_CURSO.puedePasarA(EstadoViaje.FINALIZADO));
    }

    @Test
    public void cancelarSoloAntesDeEmpezar() {
        assertTrue(EstadoViaje.SOLICITADO.puedePasarA(EstadoViaje.CANCELADO));
        assertTrue(EstadoViaje.ACEPTADO.puedePasarA(EstadoViaje.CANCELADO));
        assertFalse(EstadoViaje.EN_CURSO.puedePasarA(EstadoViaje.CANCELADO));
    }

    @Test
    public void noSePuedenSaltarEstados() {
        assertFalse(EstadoViaje.SOLICITADO.puedePasarA(EstadoViaje.EN_CURSO));
        assertFalse(EstadoViaje.SOLICITADO.puedePasarA(EstadoViaje.FINALIZADO));
        assertFalse(EstadoViaje.ACEPTADO.puedePasarA(EstadoViaje.FINALIZADO));
    }

    @Test
    public void losEstadosFinalesNoCambian() {
        for (EstadoViaje fin : new EstadoViaje[]{
                EstadoViaje.FINALIZADO, EstadoViaje.CANCELADO, EstadoViaje.SIN_TAXIS}) {
            assertTrue(fin.esFinal());
            for (EstadoViaje otro : EstadoViaje.values()) {
                assertFalse(fin + " → " + otro, fin.puedePasarA(otro));
            }
        }
    }

    @Test
    public void nuncaAUnoMismoNiANull() {
        for (EstadoViaje e : EstadoViaje.values()) {
            assertFalse(e.puedePasarA(e));
            assertFalse(e.puedePasarA(null));
        }
    }

    @Test
    public void taxiAsignadoSoloAceptadoOEnCurso() {
        assertTrue(EstadoViaje.ACEPTADO.tieneTaxiAsignado());
        assertTrue(EstadoViaje.EN_CURSO.tieneTaxiAsignado());
        assertFalse(EstadoViaje.SOLICITADO.tieneTaxiAsignado());
        assertFalse(EstadoViaje.FINALIZADO.tieneTaxiAsignado());
    }
}
