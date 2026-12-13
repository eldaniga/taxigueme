package com.example.taxigueme.view;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Menu;
import android.view.MenuItem;

import androidx.activity.EdgeToEdge;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.taxigueme.R;
import com.example.taxigueme.util.Navegacion;
import com.example.taxigueme.viewmodel.SesionViewModel;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Base de las pantallas que exigen haber iniciado sesión (pasajero y taxista).
 *
 * <p>Reúne lo que comparten: comprobar la sesión (sesión 5), colocar la barra
 * superior con setSupportActionBar y el menú de opciones de la sesión 3
 * (onCreateOptionsMenu / onOptionsItemSelected).</p>
 */
public abstract class SesionActivity extends AppCompatActivity {

    protected SesionViewModel sesion;

    /** Layout de la pantalla. Debe contener una MaterialToolbar con id "barra". */
    @LayoutRes
    protected abstract int layout();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sesion = new ViewModelProvider(this).get(SesionViewModel.class);
        if (!sesion.haySesionIniciada()) {
            Navegacion.abrirAcceso(this);
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(layout());
        MaterialToolbar barra = findViewById(R.id.barra);
        setSupportActionBar(barra);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.raiz), (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return insets;
        });
        sesion.cargarPerfil();
        // Característica 9: aviso visible mientras no haya conexión
        View avisoConexion = findViewById(R.id.avisoConexion);
        if (avisoConexion != null) {
            sesion.getConexion().observe(this, hay ->
                    avisoConexion.setVisibility(Boolean.FALSE.equals(hay) ? View.VISIBLE : View.GONE));
        }
    }

    /** Sesión 3: incorpora el XML del menú a la barra. */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_principal, menu);
        return true;
    }

    /** Sesión 3: cada opción abre su pantalla con un Intent o ejecuta su acción. */
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_historial) {
            startActivity(new Intent(this, HistorialActivity.class));
            return true;
        } else if (id == R.id.menu_ayuda) {
            startActivity(new Intent(this, AyudaActivity.class));
            return true;
        } else if (id == R.id.menu_cerrar_sesion) {
            confirmarCierreSesion();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void confirmarCierreSesion() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.cerrar_sesion)
                .setMessage(R.string.confirmar_cerrar_sesion)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.cerrar_sesion, (d, w) -> cerrarSesion())
                .show();
    }

    /**
     * Tarea que debe terminar ANTES de cerrar sesión (las escrituras en Firestore
     * necesitan estar autenticado). Por defecto, ninguna; el taxista se pone fuera
     * de servicio.
     */
    protected Task<Void> antesDeCerrarSesion() {
        return Tasks.forResult(null);
    }

    /** Espera a la tarea previa (como mucho 3 s, por si no hay red) y sale. */
    protected void cerrarSesion() {
        final boolean[] hecho = {false};
        Runnable salir = () -> {
            if (hecho[0] || isFinishing()) return;
            hecho[0] = true;
            sesion.cerrarSesion();
            Navegacion.abrirAcceso(this);
        };
        antesDeCerrarSesion().addOnCompleteListener(this, t -> salir.run());
        new Handler(Looper.getMainLooper()).postDelayed(salir, 3_000);
    }
}
