package com.example.taxigueme.viewmodel;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.taxigueme.R;
import com.example.taxigueme.model.Rol;
import com.example.taxigueme.model.Usuario;
import com.example.taxigueme.repository.AuthRepository;
import com.example.taxigueme.repository.UsuarioRepository;
import com.example.taxigueme.util.Recurso;
import com.example.taxigueme.util.ValidadorFormulario;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

/**
 * Lógica de la pantalla de acceso (registro, inicio de sesión y recuperación).
 *
 * <p>Sigue el flujo de AuthActivity de la sesión 5, pero separado de la vista:
 * valida, llama a los repositorios y publica el resultado en LiveData. Como el
 * ViewModel sobrevive al giro de pantalla, una petición en curso no se pierde.</p>
 *
 * <p>Registro en dos pasos: 1) se crea la cuenta en Authentication; 2) se guarda el
 * perfil con el rol en {@code users/{uid}} (sesión 6). Si el paso 2 falla, se borra
 * la cuenta del paso 1 para no dejar usuarios sin rol.</p>
 */
public class AuthViewModel extends ViewModel {

    private final AuthRepository auth;
    private final UsuarioRepository usuarios;

    private final MutableLiveData<Boolean> modoRegistro = new MutableLiveData<>(false);
    private final MutableLiveData<ErroresFormulario> errores = new MutableLiveData<>();
    private final MutableLiveData<Recurso<Usuario>> acceso = new MutableLiveData<>();
    private final MutableLiveData<Recurso<Boolean>> recuperacion = new MutableLiveData<>();

    public AuthViewModel() {
        this(new AuthRepository(), new UsuarioRepository());
    }

    AuthViewModel(AuthRepository auth, UsuarioRepository usuarios) {
        this.auth = auth;
        this.usuarios = usuarios;
    }

    public LiveData<Boolean> getModoRegistro() { return modoRegistro; }
    public LiveData<ErroresFormulario> getErrores() { return errores; }
    /** Resultado de registrarse o iniciar sesión: CARGANDO → EXITO(usuario) o ERROR. */
    public LiveData<Recurso<Usuario>> getAcceso() { return acceso; }
    public LiveData<Recurso<Boolean>> getRecuperacion() { return recuperacion; }

    /** Como onStart() de la sesión 5: si ya hay sesión, no se vuelve a pedir el acceso. */
    public boolean haySesionIniciada() {
        return auth.usuarioActual() != null;
    }

    public void cambiarModo(boolean registro) {
        if (Boolean.valueOf(registro).equals(modoRegistro.getValue())) return;
        modoRegistro.setValue(registro);
        errores.setValue(new ErroresFormulario());
    }

    /** La vista avisa de que ya mostró el error, para no repetirlo al girar la pantalla. */
    public void mensajeMostrado() {
        Recurso<Usuario> actual = acceso.getValue();
        if (actual != null && actual.getEstado() == Recurso.Estado.ERROR) acceso.setValue(null);
        Recurso<Boolean> rec = recuperacion.getValue();
        if (rec != null && !rec.estaCargando()) recuperacion.setValue(null);
    }

    private boolean ocupado() {
        Recurso<Usuario> actual = acceso.getValue();
        Recurso<Boolean> rec = recuperacion.getValue();
        return (actual != null && actual.estaCargando()) || (rec != null && rec.estaCargando());
    }

    // ------------------------------------------------------------------ registro

    public void registrar(String nombre, String email, String password, String confirmacion,
                          @Nullable Rol rol, String matricula) {
        if (ocupado()) return;
        ErroresFormulario e = new ErroresFormulario();
        if (!ValidadorFormulario.nombreValido(nombre)) e.nombre = R.string.error_nombre;
        if (!ValidadorFormulario.emailValido(email)) e.email = R.string.email_invalido;
        if (!ValidadorFormulario.passwordValida(password)) e.password = R.string.password_corto;
        if (!ValidadorFormulario.passwordsCoinciden(password, confirmacion)) {
            e.confirmacion = R.string.error_passwords_distintas;
        }
        if (rol == null) e.rol = R.string.error_rol;
        if (rol == Rol.TAXISTA && !ValidadorFormulario.matriculaValida(matricula)) {
            e.matricula = R.string.error_matricula;
        }
        errores.setValue(e);
        if (e.hayErrores()) return;

        Usuario perfil = new Usuario(nombre.trim(), email.trim(), rol);
        if (rol == Rol.TAXISTA) perfil.setMatricula(ValidadorFormulario.normalizarMatricula(matricula));

        acceso.setValue(Recurso.cargando());
        auth.registrar(email.trim(), password)
                .addOnSuccessListener(resultado -> guardarPerfil(resultado.getUser().getUid(), perfil))
                .addOnFailureListener(error -> acceso.setValue(Recurso.error(mensajeDeError(error, true))));
    }

    private void guardarPerfil(String uid, Usuario perfil) {
        usuarios.guardarPerfil(uid, perfil)
                .addOnSuccessListener(nada -> {
                    perfil.setUid(uid);
                    acceso.setValue(Recurso.exito(perfil));
                })
                .addOnFailureListener(error -> {
                    // Deshacer el paso 1: una cuenta sin perfil no sabría qué interfaz abrir.
                    auth.borrarCuentaActual().addOnCompleteListener(t -> auth.cerrarSesion());
                    acceso.setValue(Recurso.error(R.string.error_crear_perfil));
                });
    }

    // ------------------------------------------------------------ inicio de sesión

    public void acceder(String email, String password) {
        if (ocupado()) return;
        ErroresFormulario e = new ErroresFormulario();
        if (!ValidadorFormulario.emailValido(email)) e.email = R.string.email_invalido;
        if (password == null || password.isEmpty()) e.password = R.string.error_password_vacia;
        errores.setValue(e);
        if (e.hayErrores()) return;

        acceso.setValue(Recurso.cargando());
        auth.acceder(email.trim(), password)
                .addOnSuccessListener(resultado -> cargarPerfil(resultado.getUser().getUid()))
                .addOnFailureListener(error -> acceso.setValue(Recurso.error(mensajeDeError(error, false))));
    }

    /** Tras autenticarse, se lee el rol para saber qué interfaz mostrar. */
    private void cargarPerfil(String uid) {
        usuarios.obtenerPerfil(uid)
                .addOnSuccessListener(documento -> {
                    Usuario usuario = documento.exists() ? documento.toObject(Usuario.class) : null;
                    if (usuario == null || usuario.getRol() == null) {
                        auth.cerrarSesion();
                        acceso.setValue(Recurso.error(R.string.error_perfil_no_encontrado));
                    } else {
                        acceso.setValue(Recurso.exito(usuario));
                    }
                })
                .addOnFailureListener(error -> {
                    auth.cerrarSesion();
                    acceso.setValue(Recurso.error(mensajeDeError(error, false)));
                });
    }

    // ------------------------------------------------------- recuperar contraseña

    public void recuperarPassword(String email) {
        if (ocupado()) return;
        ErroresFormulario e = new ErroresFormulario();
        if (!ValidadorFormulario.emailValido(email)) e.email = R.string.email_invalido;
        errores.setValue(e);
        if (e.hayErrores()) return;

        recuperacion.setValue(Recurso.cargando());
        auth.recuperarPassword(email.trim())
                .addOnSuccessListener(nada -> recuperacion.setValue(Recurso.exito(true)))
                .addOnFailureListener(error -> recuperacion.setValue(Recurso.error(
                        error instanceof FirebaseNetworkException
                                ? R.string.error_sin_conexion : R.string.error_recuperacion)));
    }

    /**
     * Traduce la excepción de Firebase a un mensaje para el usuario. Al iniciar sesión
     * se da un mensaje genérico ("correo o contraseña incorrectos") para no revelar
     * si un correo tiene cuenta (sesión 5).
     */
    @StringRes
    static int mensajeDeError(Exception error, boolean registro) {
        if (error instanceof FirebaseNetworkException) return R.string.error_sin_conexion;
        if (error instanceof FirebaseTooManyRequestsException) return R.string.error_demasiados_intentos;
        if (registro && error instanceof FirebaseAuthUserCollisionException) return R.string.error_email_en_uso;
        if (registro && error instanceof FirebaseAuthWeakPasswordException) return R.string.password_corto;
        if (error instanceof FirebaseAuthInvalidUserException
                || error instanceof FirebaseAuthInvalidCredentialsException) {
            return registro ? R.string.email_invalido : R.string.error_credenciales;
        }
        return R.string.error_autenticacion;
    }
}
