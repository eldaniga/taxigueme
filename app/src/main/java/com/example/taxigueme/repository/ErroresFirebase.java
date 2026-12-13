package com.example.taxigueme.repository;

import androidx.annotation.StringRes;

import com.example.taxigueme.R;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.firestore.FirebaseFirestoreException;

/** Traduce los errores de Firestore a mensajes comprensibles para el usuario. */
public final class ErroresFirebase {

    private ErroresFirebase() {
    }

    @StringRes
    public static int mensaje(Exception error) {
        if (error instanceof FirebaseNetworkException) return R.string.error_sin_conexion;
        if (error instanceof FirebaseFirestoreException) {
            switch (((FirebaseFirestoreException) error).getCode()) {
                case UNAVAILABLE:
                case DEADLINE_EXCEEDED:
                    return R.string.error_sin_conexion;
                case PERMISSION_DENIED:
                case UNAUTHENTICATED:
                    return R.string.error_permisos;
                case FAILED_PRECONDITION:
                    return R.string.error_indice;
                case ABORTED:
                    return R.string.error_conflicto;
                default:
                    break;
            }
        }
        return R.string.error_generico;
    }
}
