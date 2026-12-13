package com.example.taxigueme.repository;

import com.example.taxigueme.model.Ubicacion;

/**
 * Publica la posición del taxi en Firestore limitando la frecuencia: solo si se ha
 * movido 10 m o han pasado 15 s. Así el mapa del pasajero se actualiza con fluidez
 * sin gastar datos, batería ni escrituras de Firestore en cada lectura del GPS.
 * Lo usan el panel del taxista y la pantalla del viaje.
 */
public class PublicadorPosicion {

    static final double DISTANCIA_MIN_M = 10;
    static final long INTERVALO_MIN_MS = 15_000;

    private final TaxiRepository taxis;
    private final String uid;
    private Ubicacion ultima;
    private long horaUltima;

    public PublicadorPosicion(TaxiRepository taxis, String uid) {
        this.taxis = taxis;
        this.uid = uid;
    }

    /** Publica si toca; devuelve true si ha escrito en Firestore. */
    public boolean publicar(Ubicacion aqui) {
        if (uid == null || aqui == null) return false;
        long ahora = System.currentTimeMillis();
        boolean seHaMovido = ultima == null || ultima.distanciaMetrosA(aqui) >= DISTANCIA_MIN_M;
        if (!seHaMovido && ahora - horaUltima < INTERVALO_MIN_MS) return false;
        marcar(aqui);
        taxis.actualizarPosicion(uid, aqui);
        return true;
    }

    /** Anota una posición ya escrita por otra vía (p. ej. al entrar en servicio). */
    public void marcar(Ubicacion u) {
        ultima = u;
        horaUltima = System.currentTimeMillis();
    }
}
