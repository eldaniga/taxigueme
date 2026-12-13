package com.example.taxigueme;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

/**
 * Clase Application: se ejecuta una vez al arrancar el proceso, antes que
 * cualquier actividad. Aquí se prepara lo que necesita toda la app.
 */
public class TaxiguemeApp extends Application {

    /** Canal de las notificaciones de viajes (Android 8+ exige canales). */
    public static final String CANAL_VIAJES = "viajes";

    @Override
    public void onCreate() {
        super.onCreate();
        crearCanalDeNotificaciones();
    }

    private void crearCanalDeNotificaciones() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationChannel canal = new NotificationChannel(CANAL_VIAJES,
                getString(R.string.canal_viajes), NotificationManager.IMPORTANCE_HIGH);
        canal.setDescription(getString(R.string.canal_viajes_descripcion));
        canal.enableVibration(true);
        getSystemService(NotificationManager.class).createNotificationChannel(canal);
    }
}
