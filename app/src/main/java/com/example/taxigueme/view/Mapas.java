package com.example.taxigueme.view;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.example.taxigueme.R;
import com.example.taxigueme.model.Ubicacion;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MapStyleOptions;

/**
 * Utilidades de Google Maps compartidas por las pantallas con mapa (sesión 8).
 */
public final class Mapas {

    /** Escuela Politécnica Superior de Linares: vista inicial antes de tener GPS. */
    public static final LatLng POSICION_INICIAL = new LatLng(38.0937, -3.6363);
    public static final float ZOOM_CALLE = 16f;
    public static final float ZOOM_CIUDAD = 13f;

    private Mapas() {
    }

    public static LatLng aLatLng(@NonNull Ubicacion u) {
        return new LatLng(u.getLat(), u.getLng());
    }

    public static Ubicacion aUbicacion(@NonNull LatLng p) {
        return new Ubicacion(p.latitude, p.longitude);
    }

    /** Ajustes comunes: controles de zoom (accesibles), brújula y estilo oscuro si procede. */
    public static void configurar(Context contexto, GoogleMap mapa) {
        mapa.getUiSettings().setZoomControlsEnabled(true);
        mapa.getUiSettings().setCompassEnabled(true);
        mapa.getUiSettings().setMapToolbarEnabled(false);
        boolean oscuro = (contexto.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        if (oscuro) {
            mapa.setMapStyle(MapStyleOptions.loadRawResourceStyle(contexto, R.raw.mapa_oscuro));
        }
    }

    /**
     * Convierte un icono vectorial en el BitmapDescriptor que necesita un marcador.
     * Se dibuja sobre un círculo de color para que destaque sobre el mapa.
     */
    public static BitmapDescriptor icono(Context contexto, @DrawableRes int icono,
                                         @ColorRes int fondo, @ColorRes int color) {
        float densidad = contexto.getResources().getDisplayMetrics().density;
        int lado = Math.round(40 * densidad);
        int margen = Math.round(8 * densidad);
        Bitmap bitmap = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888);
        Canvas lienzo = new Canvas(bitmap);
        android.graphics.Paint pincel = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        pincel.setColor(ContextCompat.getColor(contexto, fondo));
        lienzo.drawCircle(lado / 2f, lado / 2f, lado / 2f, pincel);
        pincel.setColor(0xFFFFFFFF);
        pincel.setStyle(android.graphics.Paint.Style.STROKE);
        pincel.setStrokeWidth(2 * densidad);
        lienzo.drawCircle(lado / 2f, lado / 2f, lado / 2f - densidad, pincel);
        Drawable dibujo = DrawableCompat.wrap(ContextCompat.getDrawable(contexto, icono).mutate());
        DrawableCompat.setTint(dibujo, ContextCompat.getColor(contexto, color));
        dibujo.setBounds(margen, margen, lado - margen, lado - margen);
        dibujo.draw(lienzo);
        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }
}
