package com.example.taxigueme.view;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;

import com.example.taxigueme.R;
import com.example.taxigueme.model.Ubicacion;
import com.example.taxigueme.repository.GpsLiveData;
import com.example.taxigueme.util.Recurso;
import com.example.taxigueme.viewmodel.PasajeroViewModel;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

/**
 * VISTA del pasajero: mapa con su posición (sesión 8).
 *
 * <p>Como en MapsActivity de la sesión 8, el mapa llega de forma asíncrona en
 * onMapReady; la posición puede llegar antes o después, así que cada vez que
 * cambia cualquiera de los dos se vuelve a pintar.</p>
 */
public class PasajeroActivity extends UbicacionActivity implements OnMapReadyCallback {

    private PasajeroViewModel viewModel;
    private GoogleMap mapa;
    private Marker miMarcador;
    private boolean camaraCentrada;

    @Override
    protected int layout() {
        return R.layout.activity_pasajero;
    }

    @NonNull
    @Override
    protected GpsLiveData gps() {
        if (viewModel == null) viewModel = new ViewModelProvider(this).get(PasajeroViewModel.class);
        return viewModel.getGps();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        if (savedInstanceState != null) camaraCentrada = savedInstanceState.getBoolean("centrada");

        sesion.getPerfil().observe(this, r -> {
            if (r != null && r.getEstado() == Recurso.Estado.EXITO && r.getDatos() != null) {
                getSupportActionBar().setSubtitle(getString(R.string.saludo, r.getDatos().getNombre()));
            }
        });
        findViewById(R.id.centrarButton).setOnClickListener(v -> centrarEnMi(true));

        SupportMapFragment fragment = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.mapa);
        if (fragment != null) fragment.getMapAsync(this);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putBoolean("centrada", camaraCentrada);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mapa = googleMap;
        Mapas.configurar(this, mapa);
        if (!camaraCentrada) {
            mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(Mapas.POSICION_INICIAL, Mapas.ZOOM_CIUDAD));
        }
        viewModel.getMiUbicacion().observe(this, this::mostrarMiPosicion);
    }

    private void mostrarMiPosicion(Ubicacion ubicacion) {
        if (mapa == null || ubicacion == null) return;
        LatLng punto = Mapas.aLatLng(ubicacion);
        if (miMarcador == null) {
            miMarcador = mapa.addMarker(new MarkerOptions()
                    .position(punto)
                    .title(getString(R.string.posicion_actual))
                    .icon(Mapas.icono(this, R.drawable.ic_persona, R.color.ruta_viaje, android.R.color.white))
                    .anchor(0.5f, 0.5f)
                    .zIndex(2f));
        } else {
            miMarcador.setPosition(punto);
        }
        if (!camaraCentrada) centrarEnMi(false);
    }

    private void centrarEnMi(boolean animado) {
        Ubicacion yo = viewModel.getMiUbicacion().getValue();
        if (mapa == null || yo == null) return;
        camaraCentrada = true;
        if (animado) {
            mapa.animateCamera(CameraUpdateFactory.newLatLngZoom(Mapas.aLatLng(yo), Mapas.ZOOM_CALLE));
        } else {
            mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(Mapas.aLatLng(yo), Mapas.ZOOM_CALLE));
        }
    }
}
