package com.example.taxigueme.repository;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.taxigueme.R;
import com.example.taxigueme.TaxiguemeApp;
import com.example.taxigueme.view.ArranqueActivity;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

/**
 * Recibe los mensajes de Firebase Cloud Messaging (característica 5).
 *
 * <ul>
 *   <li>Con la app en SEGUNDO PLANO, Android muestra la notificación por sí solo
 *       con el título y el texto que envía la Cloud Function.</li>
 *   <li>Con la app en PRIMER PLANO, el sistema no la muestra: llega a
 *       {@link #onMessageReceived} y la creamos nosotros.</li>
 * </ul>
 * Al tocarla se abre la pantalla de arranque, que lleva a la pantalla correcta
 * (la oferta para el taxista, el viaje para el pasajero).
 */
public class TaxiguemeMessagingService extends FirebaseMessagingService {

    /** FCM renueva el token de vez en cuando: se actualiza en el perfil. */
    @Override
    @SuppressWarnings("deprecation")
    public void onNewToken(@NonNull String token) {
        guardar(token);
    }

    /** Equivalente en la API nueva de registro (Messaging 25+). */
    @Override
    public void onRegistered(@NonNull String token) {
        guardar(token);
    }

    private void guardar(String token) {
        String uid = new AuthRepository().uidActual();
        new NotificacionesRepository().guardarToken(uid, token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage mensaje) {
        String titulo = null, texto = null;
        if (mensaje.getNotification() != null) {
            titulo = mensaje.getNotification().getTitle();
            texto = mensaje.getNotification().getBody();
        }
        if (titulo == null) titulo = mensaje.getData().get("titulo");
        if (texto == null) texto = mensaje.getData().get("texto");
        if (titulo != null) mostrar(titulo, texto);
    }

    private void mostrar(String titulo, String texto) {
        // Android 13+: sin el permiso POST_NOTIFICATIONS no se puede notificar
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        Intent abrir = new Intent(this, ArranqueActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent alTocar = PendingIntent.getActivity(this, 0, abrir,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder aviso = new NotificationCompat.Builder(this, TaxiguemeApp.CANAL_VIAJES)
                .setSmallIcon(R.drawable.ic_notificacion)
                .setColor(ContextCompat.getColor(this, R.color.taxi_amarillo))
                .setContentTitle(titulo)
                .setContentText(texto)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(texto))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setAutoCancel(true)
                .setContentIntent(alTocar);
        NotificationManagerCompat.from(this).notify((int) System.currentTimeMillis(), aviso.build());
    }
}
