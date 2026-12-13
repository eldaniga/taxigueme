package com.example.taxigueme.view;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.taxigueme.R;
import com.example.taxigueme.model.Usuario;
import com.example.taxigueme.util.Navegacion;
import com.example.taxigueme.util.Recurso;
import com.example.taxigueme.viewmodel.SesionViewModel;

/**
 * Pantalla de arranque (actividad de inicio).
 *
 * <p>Decide a dónde ir: sin sesión → acceso; con sesión → lee el rol del perfil en
 * Firestore y abre la interfaz de pasajero o de taxista. Si no puede leer el perfil
 * (por ejemplo, sin conexión) muestra el error con opción de reintentar.</p>
 */
public class ArranqueActivity extends AppCompatActivity {

    private SesionViewModel sesion;
    private View progreso;
    private View panelError;
    private TextView mensajeError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_arranque);
        progreso = findViewById(R.id.progreso);
        panelError = findViewById(R.id.panelError);
        mensajeError = findViewById(R.id.mensajeErrorTextView);

        sesion = new ViewModelProvider(this).get(SesionViewModel.class);
        if (!sesion.haySesionIniciada()) {
            Navegacion.abrirAcceso(this);
            return;
        }
        findViewById(R.id.reintentarButton).setOnClickListener(v -> sesion.cargarPerfil());
        findViewById(R.id.cerrarSesionButton).setOnClickListener(v -> {
            sesion.cerrarSesion();
            Navegacion.abrirAcceso(this);
        });
        sesion.getPerfil().observe(this, this::mostrar);
        sesion.cargarPerfil();
    }

    private void mostrar(Recurso<Usuario> recurso) {
        if (recurso == null) return;
        boolean error = recurso.getEstado() == Recurso.Estado.ERROR;
        progreso.setVisibility(error ? View.GONE : View.VISIBLE);
        panelError.setVisibility(error ? View.VISIBLE : View.GONE);
        if (error) {
            mensajeError.setText(recurso.getMensaje());
        } else if (recurso.getEstado() == Recurso.Estado.EXITO && recurso.getDatos() != null) {
            Navegacion.abrirSegunRol(this, recurso.getDatos().getRol());
        }
    }
}
