package com.example.taxigueme.model;

/**
 * Estimación del precio de un viaje. Es solo orientativa: el proyecto no incluye
 * pagos reales (ver "Alcance y límites").
 *
 * <p>Precio = bajada de bandera + precio por kilómetro, con un mínimo de percepción,
 * redondeado a 5 céntimos. Los valores son aproximados a una tarifa urbana española.</p>
 */
public final class Tarifa {

    public static final double BAJADA_BANDERA = 3.60;
    public static final double PRECIO_KM = 1.10;
    public static final double MINIMO = 5.00;
    /**
     * Las calles no van en línea recta: se multiplica la distancia directa por este
     * factor para aproximar el recorrido real.
     */
    public static final double FACTOR_RECORRIDO = 1.3;

    private Tarifa() {
    }

    /** Precio estimado en euros para una distancia en línea recta (metros). */
    public static double estimar(double distanciaRectaMetros) {
        if (distanciaRectaMetros < 0) throw new IllegalArgumentException("Distancia negativa");
        double km = distanciaRectaMetros * FACTOR_RECORRIDO / 1000.0;
        double precio = Math.max(MINIMO, BAJADA_BANDERA + km * PRECIO_KM);
        return Math.round(precio * 20) / 20.0;
    }

    /** Precio estimado entre dos puntos. */
    public static double estimar(Ubicacion origen, Ubicacion destino) {
        return estimar(origen.distanciaMetrosA(destino));
    }
}
