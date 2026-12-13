package com.example.taxigueme.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/**
 * Criterio de "el taxi que llega antes" (característica 4).
 *
 * <p>Entre los taxis LIBRES, con posición reciente y que no hayan rechazado ya
 * el viaje, se ordenan por distancia al punto de recogida; a igual distancia
 * (redondeada a 50 m), va primero el que lleva más tiempo libre esperando.</p>
 *
 * <p>Se usa en el móvil para mostrar los taxis cercanos, y la Cloud Function de
 * asignación (functions/asignacion.js) aplica exactamente las mismas reglas.</p>
 */
public final class SelectorTaxis {

    /** Dos taxis a menos de esta diferencia se consideran "igual de cerca". */
    public static final double MARGEN_EMPATE_M = 50;
    /** Un taxi sin noticias desde hace más de esto se considera desconectado. */
    public static final long ANTIGUEDAD_MAX_MS = 3 * 60_000L;

    private SelectorTaxis() {
    }

    /**
     * @param taxis       taxis candidatos (normalmente, los LIBRES)
     * @param punto       punto de referencia (recogida o posición del pasajero)
     * @param radioMetros solo taxis a esta distancia o menos (≤ 0 para no limitar)
     * @param excluidos   uids que no deben aparecer (p. ej. taxistas que ya rechazaron)
     * @param ahora       hora actual, para descartar taxis desconectados
     */
    public static List<TaxiCercano> ordenar(Collection<Taxi> taxis, Ubicacion punto, double radioMetros,
                                            Collection<String> excluidos, Date ahora) {
        List<TaxiCercano> resultado = new ArrayList<>();
        if (taxis == null || punto == null) return resultado;
        for (Taxi taxi : taxis) {
            if (!taxi.estaDisponible()) continue;
            if (excluidos != null && excluidos.contains(taxi.getUid())) continue;
            if (taxi.getActualizado() != null
                    && ahora.getTime() - taxi.getActualizado().getTime() > ANTIGUEDAD_MAX_MS) continue;
            double distancia = taxi.getUbicacion().distanciaMetrosA(punto);
            if (radioMetros > 0 && distancia > radioMetros) continue;
            resultado.add(new TaxiCercano(taxi, distancia));
        }
        Collections.sort(resultado, COMPARADOR);
        return resultado;
    }

    /** Distancia (por tramos de 50 m) y, a igualdad, más tiempo esperando primero. */
    static final Comparator<TaxiCercano> COMPARADOR = (a, b) -> {
        long tramoA = Math.round(a.getDistanciaMetros() / MARGEN_EMPATE_M);
        long tramoB = Math.round(b.getDistanciaMetros() / MARGEN_EMPATE_M);
        if (tramoA != tramoB) return Long.compare(tramoA, tramoB);
        Date libreA = a.getTaxi().getLibreDesde();
        Date libreB = b.getTaxi().getLibreDesde();
        if (libreA != null && libreB != null && !libreA.equals(libreB)) return libreA.compareTo(libreB);
        return Double.compare(a.getDistanciaMetros(), b.getDistanciaMetros());
    };
}
