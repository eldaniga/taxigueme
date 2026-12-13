package com.example.taxigueme.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.taxigueme.R;
import com.example.taxigueme.model.Usuario;
import com.example.taxigueme.repository.AuthRepository;
import com.example.taxigueme.repository.ConexionLiveData;
import com.example.taxigueme.repository.NotificacionesRepository;
import com.example.taxigueme.repository.UsuarioRepository;
import com.example.taxigueme.util.Recurso;
import com.google.firebase.FirebaseNetworkException;

/**
 * Sesión del usuario ya autenticado: carga su perfil (nombre y rol) y permite
 * cerrar sesión. Lo usan las pantallas que requieren haber iniciado sesión.
 */
public class SesionViewModel extends AndroidViewModel {

    private final AuthRepository auth;
    private final UsuarioRepository usuarios;
    private final MutableLiveData<Recurso<Usuario>> perfil = new MutableLiveData<>();
    private final NotificacionesRepository notificaciones = new NotificacionesRepository();

    private final ConexionLiveData conexion;

    public SesionViewModel(@NonNull Application app) {
        super(app);
        this.auth = new AuthRepository();
        this.usuarios = new UsuarioRepository();
        this.conexion = ConexionLiveData.getInstancia(app);
    }

    public LiveData<Recurso<Usuario>> getPerfil() { return perfil; }
    /** Característica 9: hay o no conexión, para el aviso de todas las pantallas. */
    public LiveData<Boolean> getConexion() { return conexion; }

    public boolean haySesionIniciada() {
        return auth.usuarioActual() != null;
    }

    /** Lee users/{uid}. Solo se pide una vez: al girar la pantalla se reutiliza. */
    public void cargarPerfil() {
        if (perfil.getValue() != null && perfil.getValue().getEstado() != Recurso.Estado.ERROR) return;
        String uid = auth.uidActual();
        if (uid == null) {
            perfil.setValue(Recurso.error(R.string.error_sesion_caducada));
            return;
        }
        perfil.setValue(Recurso.cargando());
        usuarios.obtenerPerfil(uid)
                .addOnSuccessListener(documento -> {
                    Usuario usuario = documento.exists() ? documento.toObject(Usuario.class) : null;
                    // Característica 5: este móvil recibirá los avisos de esta cuenta
                    if (usuario != null) notificaciones.registrarToken(uid);
                    perfil.setValue(usuario != null
                            ? Recurso.exito(usuario)
                            : Recurso.error(R.string.error_perfil_no_encontrado));
                })
                .addOnFailureListener(error -> perfil.setValue(Recurso.error(
                        error instanceof FirebaseNetworkException
                                ? R.string.error_sin_conexion : R.string.error_generico)));
    }

    public void cerrarSesion() {
        notificaciones.invalidarToken();
        auth.cerrarSesion();
        perfil.setValue(null);
    }
}
