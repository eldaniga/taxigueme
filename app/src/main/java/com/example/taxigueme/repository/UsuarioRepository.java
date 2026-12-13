package com.example.taxigueme.repository;

import com.example.taxigueme.model.Usuario;
import com.example.taxigueme.util.Constantes;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Perfiles de usuario en Cloud Firestore, colección {@code users} (sesión 6).
 *
 * <p>Cada documento se identifica con el UID de Authentication; las reglas de
 * seguridad (firestore.rules) solo dejan escribir a su propietario.</p>
 */
public class UsuarioRepository {

    private final CollectionReference usuarios;

    public UsuarioRepository() {
        this(FirebaseFirestore.getInstance());
    }

    UsuarioRepository(FirebaseFirestore db) {
        this.usuarios = db.collection(Constantes.COL_USUARIOS);
    }

    /** Crea o reemplaza el perfil (set(), como guardarPerfil en la sesión 6). */
    public Task<Void> guardarPerfil(String uid, Usuario usuario) {
        return usuarios.document(uid).set(usuario);
    }

    /** Lee el perfil; el resultado es un DocumentSnapshot que puede no existir. */
    public Task<DocumentSnapshot> obtenerPerfil(String uid) {
        return usuarios.document(uid).get();
    }
}
