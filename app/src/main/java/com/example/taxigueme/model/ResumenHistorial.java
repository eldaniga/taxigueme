package com.example.taxigueme.model;

import java.util.List;

/** Totales del historial: solo cuentan los viajes FINALIZADOS. */
public final class ResumenHistorial {

    private final int viajes;
    private final double metros;
    private final double euros;

    private ResumenHistorial(int viajes, double metros, double euros) {
        this.viajes = viajes;
        this.metros = metros;
        this.euros = euros;
    }

    public static ResumenHistorial de(List<EntradaHistorial> entradas) {
        int n = 0;
        double m = 0, e = 0;
        if (entradas != null) {
            for (EntradaHistorial h : entradas) {
                if (h.getEstado() != EstadoViaje.FINALIZADO) continue;
                n++;
                m += h.getDistanciaMetros();
                e += h.getPrecio();
            }
        }
        return new ResumenHistorial(n, m, Math.round(e * 100) / 100.0);
    }

    public int getViajes() { return viajes; }
    public double getMetros() { return metros; }
    public double getEuros() { return euros; }
}
