package com.example.taxigueme;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.PersistentCacheSettings;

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
        configurarFirestoreSinConexion();
        crearCanalDeNotificaciones();
    }

    /**
     * Característica 9: Firestore guarda en el móvil una copia de los datos leídos
     * y una cola de las escrituras pendientes. Sin red, la app sigue mostrando lo
     * último conocido y las escrituras (p. ej. una solicitud de viaje) se envían
     * solas al recuperar la conexión. Debe configurarse antes del primer uso.
     */
    private void configurarFirestoreSinConexion() {
        FirebaseFirestoreSettings ajustes = new FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder()
                        .setSizeBytes(50L * 1024 * 1024) // 50 MB
                        .build())
                .build();
        FirebaseFirestore.getInstance().setFirestoreSettings(ajustes);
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
