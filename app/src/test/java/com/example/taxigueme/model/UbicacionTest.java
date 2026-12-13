package com.example.taxigueme.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class UbicacionTest {

    private static final Ubicacion EPS_LINARES = new Ubicacion(38.0937, -3.6363);

    @Test
    public void distanciaAUnoMismoEsCero() {
        assertEquals(0.0, EPS_LINARES.distanciaMetrosA(EPS_LINARES), 0.001);
    }

    @Test
    public void unGradoDeLatitudSonUnos111Km() {
        Ubicacion a = new Ubicacion(38.0, -3.6);
        Ubicacion b = new Ubicacion(39.0, -3.6);
        assertEquals(111_195, a.distanciaMetrosA(b), 50);
    }

    @Test
    public void linaresJaenEnLineaRecta() {
        Ubicacion jaen = new Ubicacion(37.7796, -3.7849);
        // Unos 37 km en línea recta (por carretera son más)
        assertEquals(37_000, EPS_LINARES.distanciaMetrosA(jaen), 1_500);
    }

    @Test
    public void esSimetrica() {
        Ubicacion otra = new Ubicacion(38.1000, -3.6300);
        assertEquals(EPS_LINARES.distanciaMetrosA(otra), otra.distanciaMetrosA(EPS_LINARES), 1e-6);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rechazaLatitudInvalida() {
        new Ubicacion(91, 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rechazaLongitudInvalida() {
        new Ubicacion(0, 181);
    }
}
