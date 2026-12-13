package com.example.taxigueme.model;

/**
 * Ciclo de vida de un viaje (característica 8 del proyecto).
 *
 * <pre>
 *   SOLICITADO ──► ACEPTADO ──► EN_CURSO ──► FINALIZADO
 *       │              │
 *       ├──► SIN_TAXIS └──► CANCELADO
 *       └──► CANCELADO
 * </pre>
 *
 * Mientras está SOLICITADO, el servidor va ofreciendo el viaje a los taxis libres
 * (del más cercano al más lejano). La máquina de estados vive en el modelo para que
 * cliente, reglas de Firestore y Cloud Functions apliquen exactamente las mismas
 * transiciones.
 */
public enum EstadoViaje {
    SOLICITADO,
    ACEPTADO,
    EN_CURSO,
    FINALIZADO,
    CANCELADO,
    SIN_TAXIS;

    /** Indica si se permite pasar de este estado a {@code siguiente}. */
    public boolean puedePasarA(EstadoViaje siguiente) {
        if (siguiente == null) return false;
        switch (this) {
            case SOLICITADO:
                return siguiente == ACEPTADO || siguiente == CANCELADO || siguiente == SIN_TAXIS;
            case ACEPTADO:
                return siguiente == EN_CURSO || siguiente == CANCELADO;
            case EN_CURSO:
                return siguiente == FINALIZADO;
            default:
                return false; // FINALIZADO, CANCELADO y SIN_TAXIS son estados finales
        }
    }

    /** Un viaje final ya no cambia: pasa al historial. */
    public boolean esFinal() {
        return this == FINALIZADO || this == CANCELADO || this == SIN_TAXIS;
    }

    /** Hay un taxi asignado y el pasajero debe ver su posición en vivo. */
    public boolean tieneTaxiAsignado() {
        return this == ACEPTADO || this == EN_CURSO;
    }
}
