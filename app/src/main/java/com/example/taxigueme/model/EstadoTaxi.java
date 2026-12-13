package com.example.taxigueme.model;

/**
 * Situación de un taxi. Solo los taxis LIBRES pueden recibir ofertas de viaje.
 */
public enum EstadoTaxi {
    /** El taxista no trabaja: no publica posición ni recibe viajes. */
    FUERA_DE_SERVICIO,
    /** En servicio y sin viaje: candidato para la asignación automática. */
    LIBRE,
    /** Tiene una oferta pendiente de aceptar o rechazar. */
    OFRECIDO,
    /** Atendiendo un viaje (yendo a recoger o con el pasajero). */
    OCUPADO
}
