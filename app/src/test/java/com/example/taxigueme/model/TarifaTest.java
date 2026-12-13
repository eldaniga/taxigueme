package com.example.taxigueme.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TarifaTest {

    @Test
    public void viajeCortoCobraElMinimo() {
        assertEquals(Tarifa.MINIMO, Tarifa.estimar(300), 0.001);
    }

    @Test
    public void viajeDeDiezKm() {
        // 10 km rectos × 1,3 = 13 km → 3,60 + 13 × 1,10 = 17,90 €
        assertEquals(17.90, Tarifa.estimar(10_000), 0.001);
    }

    @Test
    public void redondeaACincoCentimos() {
        double precio = Tarifa.estimar(4_321);
        assertEquals(0.0, Math.round(precio * 100) % 5, 0.0);
    }

    @Test
    public void masDistanciaNuncaEsMasBarato() {
        double anterior = 0;
        for (int m = 0; m <= 50_000; m += 250) {
            double precio = Tarifa.estimar(m);
            assertTrue(precio >= anterior);
            anterior = precio;
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void rechazaDistanciaNegativa() {
        Tarifa.estimar(-1);
    }
}
