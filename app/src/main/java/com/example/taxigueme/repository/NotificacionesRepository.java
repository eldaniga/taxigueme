package com.example.taxigueme.repository;

import com.example.taxigueme.util.Constantes;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;

/**
 * Token de Firebase Cloud Messaging del dispositivo.
 *
 * <p>Cada instalación de la app tiene un token. Se guarda en users/{uid}.fcmToken
 * para que las Cloud Functions sepan a qué móvil enviar cada aviso. Al cerrar
 * sesión el token se invalida en FCM, para que esa cuenta deje de recibir avisos en
 * este móvil (la Cloud Function borra del perfil los tokens que ya no son válidos).</p>
 */
public class NotificacionesRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    /**
     * Pide el token actual a FCM y lo guarda en el perfil del usuario.
     * getToken() aparece como obsoleto en Messaging 25 (que introduce register());
     * se mantiene porque su funcionamiento es el documentado y estable.
     */
    @SuppressWarnings("deprecation")
    public void registrarToken(String uid) {
        if (uid == null) return;
        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(token -> guardarToken(uid, token));
    }

    /** Llamado también desde el servicio cuando FCM renueva el token. */
    public Task<Void> guardarToken(String uid, String token) {
        if (uid == null || token == null) return Tasks.forResult(null);
        return db.collection(Constantes.COL_USUARIOS).document(uid).update("fcmToken", token);
    }

    /**
     * Invalida el token de este dispositivo. No necesita sesión (a diferencia de una
     * escritura en Firestore), así que funciona aunque se cierre la sesión a la vez.
     */
    @SuppressWarnings("deprecation")
    public void invalidarToken() {
        FirebaseMessaging.getInstance().deleteToken();
    }
}
