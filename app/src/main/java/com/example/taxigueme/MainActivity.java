package com.example.taxigueme;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.taxigueme.model.Rol;
import com.example.taxigueme.model.Usuario;
import com.example.taxigueme.util.Recurso;
import com.example.taxigueme.view.AuthActivity;
import com.example.taxigueme.viewmodel.SesionViewModel;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.FirebaseApp;
import com.google.firebase.analytics.FirebaseAnalytics;

import java.util.Locale;

/**
 * Pantalla provisional tras iniciar sesión (como HomeActivity de la sesión 5). En el commit 7 se sustituye por la pantalla de arranque
 * que decide, según el rol del usuario, si abrir la interfaz de pasajero o de taxista.
 */
public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {

    /** Escuela Politécnica Superior de Linares: punto de referencia del mapa de prueba. */
    private static final LatLng EPS_LINARES = new LatLng(38.0937, -3.6363);

    private SesionViewModel sesion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sesion = new ViewModelProvider(this).get(SesionViewModel.class);
        // Sesión 5: una pantalla privada sin sesión vuelve al acceso.
        if (!sesion.haySesionIniciada()) {
            volverAlAcceso();
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        mostrarEstadoFirebase();

        TextView saludo = findViewById(R.id.saludoTextView);
        TextView rol = findViewById(R.id.rolTextView);
        sesion.getPerfil().observe(this, recurso -> mostrarPerfil(recurso, saludo, rol));
        sesion.cargarPerfil();
        findViewById(R.id.cerrarSesionButton).setOnClickListener(v -> {
            sesion.cerrarSesion();
            volverAlAcceso();
        });

        // Sesión 8: el mapa no está listo al crear la actividad; llega en onMapReady.
        SupportMapFragment fragment = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.mapaPrueba);
        if (fragment != null) fragment.getMapAsync(this);
    }

    /** Comprobación del commit 4: un marcador fijo para verificar la clave de Maps. */
    @Override
    public void onMapReady(@NonNull GoogleMap mapa) {
        mapa.addMarker(new MarkerOptions().position(EPS_LINARES)
                .title(getString(R.string.marcador_eps_linares)));
        mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(EPS_LINARES, 15f));
    }

    private void mostrarPerfil(Recurso<Usuario> recurso, TextView saludo, TextView rol) {
        if (recurso == null) return;
        switch (recurso.getEstado()) {
            case CARGANDO:
                rol.setText(R.string.cargando);
                break;
            case EXITO:
                Usuario usuario = recurso.getDatos();
                saludo.setText(getString(R.string.saludo, usuario.getNombre()));
                rol.setText(getString(R.string.saludo_rol, getString(
                        usuario.getRol() == Rol.TAXISTA ? R.string.rol_taxista : R.string.rol_pasajero)
                        .toLowerCase(Locale.getDefault())));
                break;
            default:
                rol.setText(recurso.getMensaje());
                break;
        }
    }

    private void volverAlAcceso() {
        Intent intent = new Intent(this, AuthActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Comprueba que el plugin google-services ha leído google-services.json:
     * si es así, Firebase se inicializa solo al arrancar la app y conoce el ID
     * del proyecto. Analytics registra el evento como en la sesión 5.
     */
    private void mostrarEstadoFirebase() {
        TextView estado = findViewById(R.id.estadoFirebase);
        if (FirebaseApp.getApps(this).isEmpty()) {
            estado.setText(R.string.firebase_no_configurado);
            return;
        }
        String proyecto = FirebaseApp.getInstance().getOptions().getProjectId();
        estado.setText(getString(R.string.firebase_conectado, proyecto));
        FirebaseAnalytics.getInstance(this).logEvent("app_inicio_comprobacion", null);
    }
}
