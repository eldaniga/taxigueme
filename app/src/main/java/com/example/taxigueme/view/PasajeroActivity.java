package com.example.taxigueme.view;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;

import com.example.taxigueme.R;
import com.example.taxigueme.model.TaxiCercano;
import com.example.taxigueme.model.Ubicacion;
import com.example.taxigueme.repository.GpsLiveData;
import com.example.taxigueme.util.Constantes;
import com.example.taxigueme.util.Recurso;
import com.example.taxigueme.viewmodel.PasajeroViewModel;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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
    /** Marcadores de los taxis visibles, por uid, para moverlos en vez de recrearlos. */
    private final Map<String, Marker> marcadoresTaxis = new HashMap<>();
    private TextView taxisTexto;
    private View taxisProgreso;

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
        taxisTexto = findViewById(R.id.taxisTextView);
        taxisProgreso = findViewById(R.id.taxisProgreso);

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
        viewModel.getTaxisCercanos().observe(this, this::mostrarTaxis);
    }

    /** Característica 2: taxis libres cercanos con marcadores que se mueven. */
    private void mostrarTaxis(Recurso<List<TaxiCercano>> recurso) {
        if (recurso == null) return;
        taxisProgreso.setVisibility(recurso.estaCargando() ? View.VISIBLE : View.GONE);
        Set<String> visibles = new HashSet<>();
        switch (recurso.getEstado()) {
            case CARGANDO:
                taxisTexto.setText(R.string.buscando_taxis);
                return; // se mantienen los marcadores que hubiera
            case EXITO:
                List<TaxiCercano> taxis = recurso.getDatos();
                TaxiCercano primero = taxis.get(0);
                taxisTexto.setText(getResources().getQuantityString(R.plurals.taxis_cerca,
                        taxis.size(), taxis.size(), distanciaLegible(primero.getDistanciaMetros()),
                        primero.minutosEstimados(Constantes.VELOCIDAD_MEDIA_KMH)));
                if (mapa != null) {
                    for (TaxiCercano tc : taxis) {
                        visibles.add(tc.getTaxi().getUid());
                        pintarTaxi(tc);
                    }
                }
                break;
            default: // VACIO o ERROR
                taxisTexto.setText(recurso.getMensaje());
                break;
        }
        // Quitar los taxis que ya no están libres o se han alejado.
        // (Iterator en vez de removeIf: removeIf no existe en Android 6, API 23.)
        Iterator<Map.Entry<String, Marker>> it = marcadoresTaxis.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Marker> entrada = it.next();
            if (!visibles.contains(entrada.getKey())) {
                entrada.getValue().remove();
                it.remove();
            }
        }
    }

    private void pintarTaxi(TaxiCercano tc) {
        LatLng punto = Mapas.aLatLng(tc.getTaxi().getUbicacion());
        Marker marcador = marcadoresTaxis.get(tc.getTaxi().getUid());
        if (marcador == null) {
            marcador = mapa.addMarker(new MarkerOptions()
                    .position(punto)
                    .icon(Mapas.icono(this, R.drawable.ic_taxi, R.color.taxi_amarillo, R.color.taxi_negro))
                    .anchor(0.5f, 0.5f));
            if (marcador != null) marcadoresTaxis.put(tc.getTaxi().getUid(), marcador);
        } else {
            MarcadorAnimado.mover(marcador, punto);
        }
        if (marcador != null) {
            marcador.setTitle(getString(R.string.taxi_a_distancia, distanciaLegible(tc.getDistanciaMetros())));
        }
    }

    static String distanciaLegible(double metros) {
        return metros < 1000
                ? String.format(Locale.getDefault(), "%d m", Math.round(metros / 10) * 10)
                : String.format(Locale.getDefault(), "%.1f km", metros / 1000);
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
