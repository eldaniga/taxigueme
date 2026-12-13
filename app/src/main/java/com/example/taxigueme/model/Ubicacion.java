package com.example.taxigueme.model;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.Exclude;

import java.util.Locale;

/**
 * Coordenada geográfica (latitud y longitud en grados).
 *
 * <p>Como en la tabla SQLite de las sesiones 4 y 7, se guardan dos números reales
 * independientes, no un texto. Firestore la convierte en un mapa {lat, lng}.</p>
 */
public class Ubicacion {

    /** Radio medio de la Tierra en metros (el que usa Android en Location.distanceBetween). */
    private static final double RADIO_TIERRA_M = 6_371_008.8;

    private double lat;
    private double lng;

    /** Constructor vacío obligatorio para que Firestore pueda crear el objeto. */
    public Ubicacion() {
    }

    public Ubicacion(double lat, double lng) {
        if (lat < -90 || lat > 90) throw new IllegalArgumentException("Latitud fuera de rango: " + lat);
        if (lng < -180 || lng > 180) throw new IllegalArgumentException("Longitud fuera de rango: " + lng);
        this.lat = lat;
        this.lng = lng;
    }

    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }
    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }

    /**
     * Distancia en línea recta (fórmula del haversine) hasta otra ubicación, en metros.
     *
     * <p>Equivale a {@code Location.distanceBetween} de la sesión 8, pero en Java puro:
     * así la misma cuenta sirve en las pruebas unitarias y se puede explicar paso a paso.
     * No es la distancia por calles.</p>
     */
    @Exclude
    public double distanciaMetrosA(@NonNull Ubicacion otra) {
        double lat1 = Math.toRadians(lat);
        double lat2 = Math.toRadians(otra.lat);
        double dLat = lat2 - lat1;
        double dLng = Math.toRadians(otra.lng - lng);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * RADIO_TIERRA_M * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }

    @NonNull
    @Override
    public String toString() {
        return String.format(Locale.US, "%.5f, %.5f", lat, lng);
    }
}
