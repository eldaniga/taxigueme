package com.example.taxigueme.model;

/** Un taxi junto con su distancia a un punto (la posición del pasajero o de recogida). */
public class TaxiCercano {

    private final Taxi taxi;
    private final double distanciaMetros;

    public TaxiCercano(Taxi taxi, double distanciaMetros) {
        this.taxi = taxi;
        this.distanciaMetros = distanciaMetros;
    }

    public Taxi getTaxi() { return taxi; }
    public double getDistanciaMetros() { return distanciaMetros; }

    /** Minutos aproximados que tardaría en llegar a velocidad urbana media. */
    public int minutosEstimados(double velocidadKmh) {
        double horas = (distanciaMetros / 1000.0) / velocidadKmh;
        return Math.max(1, (int) Math.ceil(horas * 60));
    }
}
