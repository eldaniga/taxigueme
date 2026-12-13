package com.example.taxigueme.util;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

/**
 * Envoltorio que los ViewModel publican en sus LiveData para que la vista sepa
 * en qué situación está cada dato y pinte el estado adecuado (característica 9:
 * indicadores de cargando, sin resultados y error).
 *
 * @param <T> tipo del dato (un Usuario, una lista de taxis, un Viaje...)
 */
public final class Recurso<T> {

    public enum Estado {
        /** Operación en marcha: mostrar indicador de progreso. */
        CARGANDO,
        /** Hay datos que mostrar. */
        EXITO,
        /** La operación terminó bien pero no hay nada (p. ej. sin taxis cerca). */
        VACIO,
        /** Falló: mostrar el mensaje y, si procede, un botón de reintentar. */
        ERROR
    }

    private final Estado estado;
    @Nullable private final T datos;
    @StringRes private final int mensaje;
    /** Los datos incluyen cambios hechos sin conexión que aún no ha confirmado el servidor. */
    private final boolean pendienteDeEnviar;

    private Recurso(Estado estado, @Nullable T datos, @StringRes int mensaje, boolean pendiente) {
        this.estado = estado;
        this.datos = datos;
        this.mensaje = mensaje;
        this.pendienteDeEnviar = pendiente;
    }

    private Recurso(Estado estado, @Nullable T datos, @StringRes int mensaje) {
        this(estado, datos, mensaje, false);
    }

    /** Copia marcada como pendiente de enviar al servidor (característica 9). */
    public Recurso<T> pendiente(boolean pendiente) {
        return new Recurso<>(estado, datos, mensaje, pendiente);
    }

    public boolean isPendienteDeEnviar() { return pendienteDeEnviar; }

    public static <T> Recurso<T> cargando() {
        return new Recurso<>(Estado.CARGANDO, null, 0);
    }

    public static <T> Recurso<T> exito(T datos) {
        return new Recurso<>(Estado.EXITO, datos, 0);
    }

    public static <T> Recurso<T> vacio(@StringRes int mensaje) {
        return new Recurso<>(Estado.VACIO, null, mensaje);
    }

    public static <T> Recurso<T> error(@StringRes int mensaje) {
        return new Recurso<>(Estado.ERROR, null, mensaje);
    }

    public Estado getEstado() { return estado; }
    @Nullable public T getDatos() { return datos; }
    /** Recurso de texto (R.string...) para VACIO y ERROR; 0 en los demás casos. */
    @StringRes public int getMensaje() { return mensaje; }

    public boolean estaCargando() { return estado == Estado.CARGANDO; }
}
