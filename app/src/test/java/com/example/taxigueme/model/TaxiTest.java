package com.example.taxigueme.model;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TaxiTest {

    @Test
    public void soloDisponibleSiEstaLibreYConPosicion() {
        Taxi taxi = new Taxi();
        assertFalse(taxi.estaDisponible()); // por defecto, fuera de servicio
        taxi.setEstado(EstadoTaxi.LIBRE);
        assertFalse(taxi.estaDisponible()); // sin posición todavía
        taxi.setUbicacion(new Ubicacion(38.09, -3.63));
        assertTrue(taxi.estaDisponible());
        taxi.setEstado(EstadoTaxi.OCUPADO);
        assertFalse(taxi.estaDisponible());
    }
}
