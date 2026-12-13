package com.example.taxigueme.util;

/**
 * Nombres de colecciones de Firestore, claves de extras de Intent y parámetros de
 * la aplicación. Tenerlos en un solo sitio evita errores de escritura y facilita
 * que las reglas de seguridad y las Cloud Functions usen los mismos nombres.
 */
public final class Constantes {

    private Constantes() {
    }

    // Colecciones de Firestore (la de usuarios se llama "users" como en la sesión 6)
    public static final String COL_USUARIOS = "users";
    public static final String COL_TAXIS = "taxis";
    public static final String COL_VIAJES = "viajes";

    // Claves de los extras de los Intent (sesión 1: deben coincidir en origen y destino)
    public static final String EXTRA_VIAJE_ID = "viajeId";

    /** Segundos que tiene un taxista para aceptar una oferta antes de que pase al siguiente. */
    public static final int SEGUNDOS_PARA_ACEPTAR = 20;
    /** Radio en el que se muestran al pasajero los taxis libres. */
    public static final double RADIO_TAXIS_CERCANOS_M = 5_000;
    /** Distancia mínima entre origen y destino para pedir un taxi. */
    public static final double DISTANCIA_MIN_VIAJE_M = 100;
    /** Velocidad media urbana usada para estimar el tiempo de llegada (km/h). */
    public static final double VELOCIDAD_MEDIA_KMH = 25;
}
