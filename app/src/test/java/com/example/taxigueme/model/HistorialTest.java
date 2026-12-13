package com.example.taxigueme.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;

public class HistorialTest {

    private static EntradaHistorial entrada(EstadoViaje estado, double metros, double euros) {
        return new EntradaHistorial("v", 0, estado, metros, euros, null, null);
    }

    @Test
    public void elResumenSoloCuentaViajesFinalizados() {
        ResumenHistorial r = ResumenHistorial.de(Arrays.asList(
                entrada(EstadoViaje.FINALIZADO, 2_000, 7.40),
                entrada(EstadoViaje.CANCELADO, 5_000, 12.00),
                entrada(EstadoViaje.FINALIZADO, 3_000, 9.10),
                entrada(EstadoViaje.SIN_TAXIS, 1_000, 5.00)));
        assertEquals(2, r.getViajes());
        assertEquals(5_000, r.getMetros(), 0.001);
        assertEquals(16.50, r.getEuros(), 0.001);
    }

    @Test
    public void resumenVacio() {
        assertEquals(0, ResumenHistorial.de(Collections.emptyList()).getViajes());
        assertEquals(0, ResumenHistorial.de(null).getViajes());
    }

    @Test
    public void laOtraPersonaDependeDelRol() {
        Viaje v = Viaje.nuevaSolicitud("pasajero1", "Ana",
                new Ubicacion(38.0937, -3.6363), new Ubicacion(38.1, -3.63));
        v.setId("v1");
        v.setTaxistaId("taxista1");
        v.setTaxistaNombre("Pepe");
        v.setTaxistaMatricula("1234BCD");
        v.setFinalizado(new Date(5_000));

        EntradaHistorial comoPasajero = EntradaHistorial.desde(v, "pasajero1");
        assertEquals("Pepe", comoPasajero.getOtraPersona());
        assertEquals("1234BCD", comoPasajero.getMatricula());
        assertEquals(5_000, comoPasajero.getFechaMs());

        EntradaHistorial comoTaxista = EntradaHistorial.desde(v, "taxista1");
        assertEquals("Ana", comoTaxista.getOtraPersona());
        assertNull(comoTaxista.getMatricula());
    }
}
