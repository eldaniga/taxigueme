package com.example.taxigueme.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Date;

public class ViajeTest {

    private Viaje nuevoViaje() {
        return Viaje.nuevaSolicitud("pasajero1", "Ana",
                new Ubicacion(38.0937, -3.6363), new Ubicacion(38.1000, -3.6300));
    }

    @Test
    public void nuevaSolicitudCalculaDistanciaYPrecio() {
        Viaje viaje = nuevoViaje();
        assertEquals(EstadoViaje.SOLICITADO, viaje.getEstado());
        assertTrue(viaje.getDistanciaMetros() > 0);
        assertEquals(Tarifa.estimar(viaje.getDistanciaMetros()), viaje.getPrecioEstimado(), 0.001);
        assertTrue(viaje.getTaxistasDescartados().isEmpty());
    }

    @Test
    public void recorridoCompletoAnotaLasHoras() {
        Viaje viaje = nuevoViaje();
        viaje.cambiarEstado(EstadoViaje.ACEPTADO, new Date(1000));
        viaje.cambiarEstado(EstadoViaje.EN_CURSO, new Date(2000));
        viaje.cambiarEstado(EstadoViaje.FINALIZADO, new Date(3000));
        assertEquals(EstadoViaje.FINALIZADO, viaje.getEstado());
        assertNotNull(viaje.getAceptado());
        assertEquals(2000, viaje.getIniciado().getTime());
        assertEquals(3000, viaje.getFinalizado().getTime());
    }

    @Test(expected = IllegalStateException.class)
    public void transicionInvalidaLanzaExcepcion() {
        nuevoViaje().cambiarEstado(EstadoViaje.FINALIZADO, new Date());
    }

    @Test
    public void implicaATaxistaOfrecidoOAsignado() {
        Viaje viaje = nuevoViaje();
        assertFalse(viaje.implicaATaxista("t1"));
        viaje.setTaxistaOfrecidoId("t1");
        assertTrue(viaje.implicaATaxista("t1"));
        viaje.setTaxistaId("t2");
        assertTrue(viaje.implicaATaxista("t2"));
        assertFalse(viaje.implicaATaxista(null));
    }
}
