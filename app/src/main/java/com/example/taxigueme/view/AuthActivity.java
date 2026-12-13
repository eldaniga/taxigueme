package com.example.taxigueme.view;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.taxigueme.MainActivity;
import com.example.taxigueme.R;
import com.example.taxigueme.model.Rol;
import com.example.taxigueme.model.Usuario;
import com.example.taxigueme.util.Recurso;
import com.example.taxigueme.viewmodel.AuthViewModel;
import com.example.taxigueme.viewmodel.ErroresFormulario;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.analytics.FirebaseAnalytics;

/**
 * VISTA de acceso: registro, inicio de sesión y recuperación de contraseña.
 *
 * <p>Parte de AuthActivity de la sesión 5. La diferencia es que aquí la actividad
 * solo muestra y recoge datos: la validación y las llamadas a Firebase están en
 * {@link AuthViewModel}, y esta clase observa sus LiveData para pintar cada estado
 * (cargando, error, éxito).</p>
 */
public class AuthActivity extends AppCompatActivity {

    private AuthViewModel viewModel;
    private FirebaseAnalytics analytics;

    private TextView subtitulo;
    private MaterialButtonToggleGroup modoGrupo;
    private TextInputLayout nombreLayout, emailLayout, passwordLayout, confirmacionLayout, matriculaLayout;
    private TextInputEditText nombreInput, emailInput, passwordInput, confirmacionInput, matriculaInput;
    private View camposRegistro;
    private RadioGroup rolGrupo;
    private TextView rolError;
    private LinearProgressIndicator progreso;
    private Button accionButton, recuperarButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_auth);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.raiz), (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return insets;
        });

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        analytics = FirebaseAnalytics.getInstance(this);
        if (savedInstanceState == null) analytics.logEvent("auth_screen_open", null);

        enlazarVistas();
        configurarEventos();
        observarViewModel();
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Sesión 5: si la sesión sigue activa, no se vuelve a pedir el acceso.
        if (viewModel.haySesionIniciada() && !enCurso()) abrirInicio();
    }

    private void enlazarVistas() {
        subtitulo = findViewById(R.id.subtituloTextView);
        modoGrupo = findViewById(R.id.modoGrupo);
        nombreLayout = findViewById(R.id.nombreLayout);
        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        confirmacionLayout = findViewById(R.id.confirmacionLayout);
        matriculaLayout = findViewById(R.id.matriculaLayout);
        nombreInput = findViewById(R.id.nombreEditText);
        emailInput = findViewById(R.id.emailEditText);
        passwordInput = findViewById(R.id.passwordEditText);
        confirmacionInput = findViewById(R.id.confirmacionEditText);
        matriculaInput = findViewById(R.id.matriculaEditText);
        camposRegistro = findViewById(R.id.camposRegistro);
        rolGrupo = findViewById(R.id.rolGrupo);
        rolError = findViewById(R.id.rolErrorTextView);
        progreso = findViewById(R.id.progreso);
        accionButton = findViewById(R.id.accionButton);
        recuperarButton = findViewById(R.id.recuperarButton);
    }

    private void configurarEventos() {
        modoGrupo.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (marcado) viewModel.cambiarModo(id == R.id.modoRegistroButton);
        });
        // Sesión 2: setOnCheckedChangeListener recibe la opción elegida del RadioGroup
        rolGrupo.setOnCheckedChangeListener((grupo, id) -> {
            matriculaLayout.setVisibility(id == R.id.rolTaxistaRadio ? View.VISIBLE : View.GONE);
            rolError.setVisibility(View.GONE);
        });
        accionButton.setOnClickListener(v -> enviar());
        recuperarButton.setOnClickListener(v -> viewModel.recuperarPassword(texto(emailInput)));
        // "Hecho" en el teclado equivale a pulsar el botón principal
        TextView.OnEditorActionListener alPulsarHecho = (v, accion, evento) -> {
            if (accion != EditorInfo.IME_ACTION_DONE) return false;
            enviar();
            return true;
        };
        passwordInput.setOnEditorActionListener(alPulsarHecho);
        matriculaInput.setOnEditorActionListener(alPulsarHecho);
    }

    private void enviar() {
        if (Boolean.TRUE.equals(viewModel.getModoRegistro().getValue())) {
            viewModel.registrar(texto(nombreInput), texto(emailInput), texto(passwordInput),
                    texto(confirmacionInput), rolElegido(), texto(matriculaInput));
        } else {
            viewModel.acceder(texto(emailInput), texto(passwordInput));
        }
    }

    private void observarViewModel() {
        viewModel.getModoRegistro().observe(this, this::mostrarModo);
        viewModel.getErrores().observe(this, this::mostrarErrores);
        viewModel.getAcceso().observe(this, this::mostrarAcceso);
        viewModel.getRecuperacion().observe(this, this::mostrarRecuperacion);
    }

    private void mostrarModo(boolean registro) {
        modoGrupo.check(registro ? R.id.modoRegistroButton : R.id.modoAccederButton);
        subtitulo.setText(registro ? R.string.subtitulo_registro : R.string.subtitulo_acceder);
        nombreLayout.setVisibility(registro ? View.VISIBLE : View.GONE);
        camposRegistro.setVisibility(registro ? View.VISIBLE : View.GONE);
        recuperarButton.setVisibility(registro ? View.GONE : View.VISIBLE);
        accionButton.setText(registro ? R.string.registrar : R.string.acceder);
        passwordInput.setImeOptions(registro ? EditorInfo.IME_ACTION_NEXT : EditorInfo.IME_ACTION_DONE);
    }

    private void mostrarErrores(@Nullable ErroresFormulario e) {
        if (e == null) return;
        ponerError(nombreLayout, e.nombre);
        ponerError(emailLayout, e.email);
        ponerError(passwordLayout, e.password);
        ponerError(confirmacionLayout, e.confirmacion);
        ponerError(matriculaLayout, e.matricula);
        rolError.setVisibility(e.rol != 0 ? View.VISIBLE : View.GONE);
    }

    private void mostrarAcceso(@Nullable Recurso<Usuario> recurso) {
        boolean cargando = recurso != null && recurso.estaCargando();
        mostrarCargando(cargando || enRecuperacion());
        if (recurso == null) return;
        switch (recurso.getEstado()) {
            case EXITO:
                analytics.logEvent(Boolean.TRUE.equals(viewModel.getModoRegistro().getValue())
                        ? "auth_register_success" : "auth_login_success", null);
                abrirInicio();
                break;
            case ERROR:
                Snackbar.make(accionButton, recurso.getMensaje(), Snackbar.LENGTH_LONG).show();
                viewModel.mensajeMostrado();
                break;
            default:
                break;
        }
    }

    private void mostrarRecuperacion(@Nullable Recurso<Boolean> recurso) {
        mostrarCargando(enRecuperacion() || enCurso());
        if (recurso == null || recurso.estaCargando()) return;
        int mensaje = recurso.getEstado() == Recurso.Estado.EXITO
                ? R.string.recuperacion_enviada : recurso.getMensaje();
        Snackbar.make(accionButton, mensaje, Snackbar.LENGTH_LONG).show();
        viewModel.mensajeMostrado();
    }

    /** Durante una petición se bloquea el formulario para evitar dobles envíos. */
    private void mostrarCargando(boolean cargando) {
        progreso.setVisibility(cargando ? View.VISIBLE : View.INVISIBLE);
        accionButton.setEnabled(!cargando);
        recuperarButton.setEnabled(!cargando);
        modoGrupo.setEnabled(!cargando);
    }

    private boolean enCurso() {
        Recurso<Usuario> r = viewModel.getAcceso().getValue();
        return r != null && r.estaCargando();
    }

    private boolean enRecuperacion() {
        Recurso<Boolean> r = viewModel.getRecuperacion().getValue();
        return r != null && r.estaCargando();
    }

    @Nullable
    private Rol rolElegido() {
        int id = rolGrupo.getCheckedRadioButtonId();
        if (id == R.id.rolPasajeroRadio) return Rol.PASAJERO;
        if (id == R.id.rolTaxistaRadio) return Rol.TAXISTA;
        return null;
    }

    private static void ponerError(TextInputLayout campo, @StringRes int mensaje) {
        campo.setError(mensaje != 0 ? campo.getContext().getString(mensaje) : null);
    }

    private static String texto(TextInputEditText campo) {
        return campo.getText() != null ? campo.getText().toString() : "";
    }

    /** Sesión 5: las banderas impiden volver con "Atrás" a la pantalla de acceso. */
    private void abrirInicio() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
