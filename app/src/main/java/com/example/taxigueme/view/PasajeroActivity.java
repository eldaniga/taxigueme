package com.example.taxigueme.view;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.taxigueme.R;
import com.example.taxigueme.model.TaxiCercano;
import com.example.taxigueme.model.Ubicacion;
import com.example.taxigueme.model.Usuario;
import com.example.taxigueme.model.Viaje;
import com.example.taxigueme.repository.GpsLiveData;
import com.example.taxigueme.util.Constantes;
import com.example.taxigueme.util.Formato;
import com.example.taxigueme.util.Recurso;
import com.example.taxigueme.viewmodel.PasajeroViewModel;
import com.example.taxigueme.viewmodel.PasajeroViewModel.ModoSeleccion;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.snackbar.Snackbar;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * VISTA del pasajero (características 2 y 3).
 *
 * <ul>
 *   <li>Mapa con su posición y los taxis libres cercanos (sesión 8).</li>
 *   <li>Solicitud: al tocar el mapa se fija el destino (o el origen, si se elige
 *       "Origen"); se dibuja la ruta recta con PolylineOptions y se muestra la
 *       distancia y el precio estimado.</li>
 * </ul>
 */
public class PasajeroActivity extends UbicacionActivity implements OnMapReadyCallback {

    private PasajeroViewModel viewModel;
    private GoogleMap mapa;
    private Marker miMarcador, marcadorOrigen, marcadorDestino;
    private Polyline ruta;
    private boolean camaraCentrada;
    private boolean viajeActivoAbierto;
    private Usuario perfil;
    /** Marcadores de los taxis visibles, por uid, para moverlos en vez de recrearlos. */
    private final Map<String, Marker> marcadoresTaxis = new HashMap<>();

    private TextView taxisTexto, origenTexto, destinoTexto, resumenTexto;
    private View taxisProgreso, solicitudPanel, viajeActivoPanel;
    private Button pedirTaxiButton, usarMiPosicionButton;
    private MaterialButtonToggleGroup modoPuntoGrupo;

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
        if (savedInstanceState != null) {
            camaraCentrada = savedInstanceState.getBoolean("centrada");
            viajeActivoAbierto = savedInstanceState.getBoolean("viajeAbierto");
        }
        enlazarVistas();

        sesion.getPerfil().observe(this, r -> {
            if (r != null && r.getEstado() == Recurso.Estado.EXITO && r.getDatos() != null) {
                perfil = r.getDatos();
                getSupportActionBar().setSubtitle(getString(R.string.saludo, perfil.getNombre()));
            }
        });
        viewModel.getModo().observe(this, m -> modoPuntoGrupo.check(
                m == ModoSeleccion.ORIGEN ? R.id.modoOrigenButton : R.id.modoDestinoButton));
        viewModel.getOrigen().observe(this, u -> actualizarSolicitud());
        viewModel.getDestino().observe(this, u -> actualizarSolicitud());
        viewModel.getSolicitud().observe(this, this::mostrarSolicitud);
        viewModel.getViajeActivo().observe(this, this::mostrarViajeActivo);

        SupportMapFragment fragment = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.mapa);
        if (fragment != null) fragment.getMapAsync(this);
    }

    private void enlazarVistas() {
        taxisTexto = findViewById(R.id.taxisTextView);
        taxisProgreso = findViewById(R.id.taxisProgreso);
        solicitudPanel = findViewById(R.id.solicitudPanel);
        viajeActivoPanel = findViewById(R.id.viajeActivoPanel);
        origenTexto = findViewById(R.id.origenTextView);
        destinoTexto = findViewById(R.id.destinoTextView);
        resumenTexto = findViewById(R.id.resumenTextView);
        pedirTaxiButton = findViewById(R.id.pedirTaxiButton);
        usarMiPosicionButton = findViewById(R.id.usarMiPosicionButton);
        modoPuntoGrupo = findViewById(R.id.modoPuntoGrupo);

        findViewById(R.id.centrarButton).setOnClickListener(v -> centrarEnMi(true));
        modoPuntoGrupo.addOnButtonCheckedListener((g, id, marcado) -> {
            if (marcado) viewModel.cambiarModo(id == R.id.modoOrigenButton
                    ? ModoSeleccion.ORIGEN : ModoSeleccion.DESTINO);
        });
        usarMiPosicionButton.setOnClickListener(v -> viewModel.usarMiPosicionComoOrigen());
        findViewById(R.id.limpiarButton).setOnClickListener(v -> viewModel.limpiar());
        pedirTaxiButton.setOnClickListener(v -> viewModel.pedirTaxi(perfil));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putBoolean("centrada", camaraCentrada);
        estado.putBoolean("viajeAbierto", viajeActivoAbierto);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mapa = googleMap;
        Mapas.configurar(this, mapa);
        // Hueco inferior para que el botón de centrar no tape los controles de zoom
        mapa.setPadding(0, 0, 0, Math.round(88 * getResources().getDisplayMetrics().density));
        if (!camaraCentrada) {
            mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(Mapas.POSICION_INICIAL, Mapas.ZOOM_CIUDAD));
        }
        // Característica 3: tocar el mapa fija el origen o el destino
        mapa.setOnMapClickListener(p -> {
            if (solicitudPanel.getVisibility() == View.VISIBLE) viewModel.puntoElegido(Mapas.aUbicacion(p));
        });
        viewModel.getMiUbicacion().observe(this, this::mostrarMiPosicion);
        viewModel.getTaxisCercanos().observe(this, this::mostrarTaxis);
        actualizarSolicitud();
    }

    // ------------------------------------------------------------- mi posición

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

    // ----------------------------------------------------------- taxis cercanos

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
                        taxis.size(), taxis.size(), Formato.distancia(primero.getDistanciaMetros()),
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
            marcador.setTitle(getString(R.string.taxi_a_distancia, Formato.distancia(tc.getDistanciaMetros())));
        }
    }

    // ---------------------------------------------------------------- solicitud

    /** Repinta origen, destino, ruta y precio cada vez que cambia algún punto. */
    private void actualizarSolicitud() {
        Ubicacion origen = viewModel.getOrigen().getValue();
        Ubicacion destino = viewModel.getDestino().getValue();
        boolean origenPropio = viewModel.origenEsMiPosicion();

        origenTexto.setText(origen == null ? getString(R.string.origen_esperando_gps)
                : origenPropio ? getString(R.string.origen_mi_posicion) : getString(R.string.origen_elegido));
        usarMiPosicionButton.setVisibility(origenPropio ? View.GONE : View.VISIBLE);
        destinoTexto.setText(destino == null ? R.string.destino_sin_elegir : R.string.destino_elegido);

        double metros = viewModel.distanciaMetros();
        resumenTexto.setVisibility(metros >= 0 ? View.VISIBLE : View.GONE);
        if (metros >= 0) {
            resumenTexto.setText(getString(R.string.resumen_viaje,
                    Formato.distancia(metros), Formato.precio(viewModel.precioEstimado())));
        }
        pedirTaxiButton.setEnabled(origen != null && destino != null);

        if (mapa == null) return;
        // Origen: solo se dibuja si no es la propia posición (esa ya tiene su marcador)
        marcadorOrigen = colocar(marcadorOrigen, origenPropio ? null : origen,
                BitmapDescriptorFactory.HUE_GREEN, R.string.origen);
        marcadorDestino = colocar(marcadorDestino, destino, BitmapDescriptorFactory.HUE_RED, R.string.destino);
        // Sesión 8: PolylineOptions une los puntos con un segmento recto (no sigue calles)
        if (ruta != null) ruta.remove();
        ruta = null;
        if (origen != null && destino != null) {
            ruta = mapa.addPolyline(new PolylineOptions()
                    .add(Mapas.aLatLng(origen), Mapas.aLatLng(destino))
                    .width(10f)
                    .color(ContextCompat.getColor(this, R.color.ruta_viaje))
                    .geodesic(true));
        }
    }

    private Marker colocar(Marker actual, Ubicacion u, float color, int titulo) {
        if (u == null) {
            if (actual != null) actual.remove();
            return null;
        }
        if (actual != null) {
            actual.setPosition(Mapas.aLatLng(u));
            return actual;
        }
        return mapa.addMarker(new MarkerOptions().position(Mapas.aLatLng(u))
                .title(getString(titulo))
                .icon(BitmapDescriptorFactory.defaultMarker(color)));
    }

    private void mostrarSolicitud(Recurso<String> recurso) {
        if (recurso == null) return;
        if (recurso.getEstado() == Recurso.Estado.EXITO) {
            viajeActivoAbierto = true;
            abrirViaje(recurso.getDatos());
        } else if (recurso.getEstado() == Recurso.Estado.ERROR) {
            Snackbar.make(pedirTaxiButton, recurso.getMensaje(), Snackbar.LENGTH_LONG).show();
        }
        viewModel.solicitudAtendida();
    }

    /** Si hay un viaje sin terminar, se ofrece volver a él (y se abre solo la primera vez). */
    private void mostrarViajeActivo(Recurso<List<Viaje>> recurso) {
        Viaje activo = recurso != null && recurso.getEstado() == Recurso.Estado.EXITO
                ? recurso.getDatos().get(0) : null;
        viajeActivoPanel.setVisibility(activo != null ? View.VISIBLE : View.GONE);
        solicitudPanel.setVisibility(activo != null ? View.GONE : View.VISIBLE);
        if (activo != null) {
            findViewById(R.id.verViajeButton).setOnClickListener(v -> abrirViaje(activo.getId()));
            if (!viajeActivoAbierto) {
                viajeActivoAbierto = true;
                abrirViaje(activo.getId());
            }
        }
    }

    /** Sesión 1: el id del viaje viaja como extra del Intent. */
    private void abrirViaje(String viajeId) {
        Intent intent = new Intent(this, ViajeActivity.class);
        intent.putExtra(Constantes.EXTRA_VIAJE_ID, viajeId);
        startActivity(intent);
    }
}
