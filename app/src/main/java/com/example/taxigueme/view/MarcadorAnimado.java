package com.example.taxigueme.view;

import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;

import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;

/**
 * Mueve un marcador de forma suave hasta su nueva posición, en vez de "saltar".
 * Las posiciones de los taxis llegan cada pocos segundos; interpolando entre la
 * anterior y la nueva, el taxi parece avanzar por el mapa.
 */
public final class MarcadorAnimado {

    private static final long DURACION_MS = 1_000;

    private MarcadorAnimado() {
    }

    public static void mover(Marker marcador, LatLng destino) {
        LatLng origen = marcador.getPosition();
        if (origen.equals(destino)) return;
        ValueAnimator animacion = ValueAnimator.ofFloat(0f, 1f);
        animacion.setDuration(DURACION_MS);
        animacion.setInterpolator(new LinearInterpolator());
        animacion.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            marcador.setPosition(new LatLng(
                    origen.latitude + (destino.latitude - origen.latitude) * f,
                    origen.longitude + (destino.longitude - origen.longitude) * f));
        });
        animacion.start();
    }
}
