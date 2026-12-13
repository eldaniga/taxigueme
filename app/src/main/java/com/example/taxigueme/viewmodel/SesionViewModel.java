package com.example.taxigueme.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.taxigueme.R;
import com.example.taxigueme.model.Usuario;
import com.example.taxigueme.repository.AuthRepository;
import com.example.taxigueme.repository.NotificacionesRepository;
import com.example.taxigueme.repository.UsuarioRepository;
import com.example.taxigueme.util.Recurso;
import com.google.firebase.FirebaseNetworkException;

/**
 * Sesión del usuario ya autenticado: carga su perfil (nombre y rol) y permite
 * cerrar sesión. Lo usan las pantallas que requieren haber iniciado sesión.
 */
public class SesionViewModel extends ViewModel {

    private final AuthRepository auth;
    private final UsuarioRepository usuarios;
    private final MutableLiveData<Recurso<Usuario>> perfil = new MutableLiveData<>();
    private final NotificacionesRepository notificaciones = new NotificacionesRepository();

    public SesionViewModel() {
        this(new AuthRepository(), new UsuarioRepository());
    }

    SesionViewModel(AuthRepository auth, UsuarioRepository usuarios) {
        this.auth = auth;
        this.usuarios = usuarios;
    }

    public LiveData<Recurso<Usuario>> getPerfil() { return perfil; }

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
