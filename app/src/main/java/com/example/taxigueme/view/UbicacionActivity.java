package com.example.taxigueme.view;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;

import com.example.taxigueme.R;
import com.example.taxigueme.repository.GpsLiveData;

/**
 * Base de las pantallas que necesitan la ubicación (pasajero y taxista).
 *
 * <p>Gestiona el permiso igual que la sesión 7: se piden ACCESS_FINE_LOCATION y
 * ACCESS_COARSE_LOCATION juntos, y en onRequestPermissionsResult se vuelve a comprobar
 * que se concedió el PRECISO. Muestra un aviso con la acción adecuada para cada caso:
 * conceder el permiso, abrir los ajustes de la app o activar el GPS.</p>
 */
public abstract class UbicacionActivity extends SesionActivity {

    private static final int LOCATION_REQUEST = 225; // mismo código que en la sesión 7

    private View aviso;
    private TextView avisoTexto;
    private Button avisoBoton;
    private boolean permisoYaPedido;

    /** GPS del ViewModel de la pantalla. */
    @NonNull
    protected abstract GpsLiveData gps();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        aviso = findViewById(R.id.avisoGps);
        avisoTexto = findViewById(R.id.avisoGpsTexto);
        avisoBoton = findViewById(R.id.avisoGpsBoton);
        if (savedInstanceState != null) permisoYaPedido = savedInstanceState.getBoolean("pedido");
        gps().getEstado().observe(this, this::mostrarEstadoGps);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putBoolean("pedido", permisoYaPedido);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Al volver de los ajustes puede que el usuario haya activado el GPS o el permiso.
        if (!GpsLiveData.tienePermisoPreciso(this) && !permisoYaPedido) solicitarPermiso();
        else gps().reintentar();
    }

    private void solicitarPermiso() {
        permisoYaPedido = true;
        // Sesión 7: en Android 12+ pedir ambos permite elegir ubicación aproximada o precisa.
        ActivityCompat.requestPermissions(this, new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION}, LOCATION_REQUEST);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_REQUEST) gps().reintentar();
    }

    private void mostrarEstadoGps(GpsLiveData.Estado estado) {
        if (aviso == null) return;
        switch (estado) {
            case SIN_PERMISO:
                aviso.setVisibility(View.VISIBLE);
                avisoTexto.setText(R.string.aviso_sin_permiso);
                boolean puedePreguntar = !permisoYaPedido || ActivityCompat
                        .shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION);
                avisoBoton.setVisibility(View.VISIBLE);
                avisoBoton.setText(puedePreguntar ? R.string.conceder_permiso : R.string.abrir_ajustes);
                avisoBoton.setOnClickListener(v -> {
                    if (puedePreguntar) solicitarPermiso();
                    else abrirAjustesDeLaApp();
                });
                break;
            case GPS_DESACTIVADO:
                aviso.setVisibility(View.VISIBLE);
                avisoTexto.setText(R.string.gps_desactivado);
                avisoBoton.setVisibility(View.VISIBLE);
                avisoBoton.setText(R.string.activar_gps);
                // Sesión 7: se invita a activar el GPS; la app no puede activarlo sola.
                avisoBoton.setOnClickListener(v ->
                        startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
                break;
            case ESPERANDO:
                aviso.setVisibility(View.VISIBLE);
                avisoTexto.setText(R.string.esperando_gps);
                avisoBoton.setVisibility(View.GONE);
                break;
            default:
                aviso.setVisibility(View.GONE);
                break;
        }
    }

    /** Si el usuario marcó "no volver a preguntar", solo puede concederlo desde los ajustes. */
    private void abrirAjustesDeLaApp() {
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", getPackageName(), null)));
    }
}
