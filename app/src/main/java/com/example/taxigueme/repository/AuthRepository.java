package com.example.taxigueme.repository;

import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * Acceso a Firebase Authentication (sesión 5).
 *
 * <p>Las operaciones devuelven la {@link Task} de Firebase: son asíncronas y el
 * ViewModel actúa cuando terminan, con addOnSuccessListener / addOnFailureListener,
 * igual que en la sesión 5. Ninguna pantalla usa FirebaseAuth directamente.</p>
 */
public class AuthRepository {

    private final FirebaseAuth auth;

    public AuthRepository() {
        this(FirebaseAuth.getInstance());
    }

    AuthRepository(FirebaseAuth auth) {
        this.auth = auth;
    }

    /** Usuario con sesión iniciada o null. El SDK recuerda la sesión entre ejecuciones. */
    @Nullable
    public FirebaseUser usuarioActual() {
        return auth.getCurrentUser();
    }

    @Nullable
    public String uidActual() {
        FirebaseUser usuario = auth.getCurrentUser();
        return usuario != null ? usuario.getUid() : null;
    }

    public Task<AuthResult> registrar(String email, String password) {
        return auth.createUserWithEmailAndPassword(email, password);
    }

    public Task<AuthResult> acceder(String email, String password) {
        return auth.signInWithEmailAndPassword(email, password);
    }

    public Task<Void> recuperarPassword(String email) {
        return auth.sendPasswordResetEmail(email);
    }

    /**
     * Borra la cuenta recién creada. Se usa si falla la creación del perfil en
     * Firestore, para no dejar cuentas "a medias" sin rol.
     */
    public Task<Void> borrarCuentaActual() {
        FirebaseUser usuario = auth.getCurrentUser();
        if (usuario == null) throw new IllegalStateException("No hay sesión iniciada");
        return usuario.delete();
    }

    public void cerrarSesion() {
        auth.signOut();
    }
}
