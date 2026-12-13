package com.example.taxigueme.view;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.taxigueme.R;
import com.example.taxigueme.model.EstadoTaxi;
import com.example.taxigueme.model.Taxi;
import com.example.taxigueme.model.Ubicacion;
import com.example.taxigueme.model.Usuario;
import com.example.taxigueme.model.Viaje;
import com.example.taxigueme.repository.GpsLiveData;
import com.example.taxigueme.util.Constantes;
import com.example.taxigueme.util.Recurso;
import com.example.taxigueme.viewmodel.TaxistaViewModel;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * VISTA del panel del taxista (característica 7).
 *
 * <p>El interruptor refleja SIEMPRE el estado guardado en Firestore (no el que el
 * usuario acaba de tocar): si la escritura falla, vuelve a su posición real.</p>
 */
public class TaxistaActivity extends UbicacionActivity implements OnMapReadyCallback {

    /** Cada 30 s se avisa al servidor de que el taxi sigue conectado. */
    private static final long INTERVALO_LATIDO_MS = 30_000;

    private TaxistaViewModel viewModel;
    private GoogleMap mapa;
    private Marker miMarcador;
    private boolean camaraCentrada;
    private Usuario perfil;

    private MaterialSwitch servicioSwitch;
    private TextView estadoTexto, detalleTexto;
    private View indicador, progreso;
    private boolean actualizandoSwitch;
    private DialogoOferta dialogoOferta;
    private View verViajeButton;
    /** Para abrir automáticamente el viaje en curso solo una vez. */
    private String viajeAbierto;

    private final Handler temporizador = new Handler(Looper.getMainLooper());
    private final Runnable latido = new Runnable() {
        @Override
        public void run() {
            viewModel.latido();
            temporizador.postDelayed(this, INTERVALO_LATIDO_MS);
        }
    };

    @Override
    protected int layout() {
        return R.layout.activity_taxista;
    }

    @NonNull
    @Override
    protected GpsLiveData gps() {
        if (viewModel == null) viewModel = new ViewModelProvider(this).get(TaxistaViewModel.class);
        return viewModel.getGps();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        servicioSwitch = findViewById(R.id.servicioSwitch);
        estadoTexto = findViewById(R.id.estadoTextView);
        detalleTexto = findViewById(R.id.detalleTextView);
        indicador = findViewById(R.id.indicadorEstado);
        progreso = findViewById(R.id.progreso);
        verViajeButton = findViewById(R.id.verViajeButton);
        if (savedInstanceState != null) viajeAbierto = savedInstanceState.getString("viajeAbierto");

        sesion.getPerfil().observe(this, r -> {
            if (r != null && r.getEstado() == Recurso.Estado.EXITO && r.getDatos() != null) {
                perfil = r.getDatos();
                getSupportActionBar().setSubtitle(getString(R.string.saludo, perfil.getNombre()));
            }
        });
        servicioSwitch.setOnCheckedChangeListener((boton, marcado) -> {
            if (!actualizandoSwitch) viewModel.cambiarServicio(marcado, perfil);
        });
        viewModel.getMiTaxi().observe(this, this::mostrarTaxi);
        viewModel.getOperacion().observe(this, this::mostrarOperacion);
        viewModel.getOferta().observe(this, this::mostrarOferta);
        viewModel.getAceptacion().observe(this, this::mostrarAceptacion);
        // Cada posición nueva del GPS se publica (si está en servicio)
        viewModel.getMiUbicacion().observe(this, u -> {
            viewModel.posicionRecibida(u);
            mostrarMiPosicion(u);
        });

        SupportMapFragment fragment = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.mapa);
        if (fragment != null) fragment.getMapAsync(this);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putString("viajeAbierto", viajeAbierto);
    }

    @Override
    protected void onDestroy() {
        if (dialogoOferta != null) dialogoOferta.cerrar();
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        temporizador.postDelayed(latido, INTERVALO_LATIDO_MS);
    }

    @Override
    protected void onPause() {
        temporizador.removeCallbacks(latido);
        super.onPause();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mapa = googleMap;
        Mapas.configurar(this, mapa);
        mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(Mapas.POSICION_INICIAL, Mapas.ZOOM_CIUDAD));
        mostrarMiPosicion(viewModel.getMiUbicacion().getValue());
    }

    private void mostrarMiPosicion(Ubicacion u) {
        if (mapa == null || u == null) return;
        if (miMarcador == null) {
            miMarcador = mapa.addMarker(new MarkerOptions()
                    .position(Mapas.aLatLng(u))
                    .title(getString(R.string.mi_taxi))
                    .icon(Mapas.icono(this, R.drawable.ic_taxi, R.color.taxi_amarillo, R.color.taxi_negro))
                    .anchor(0.5f, 0.5f));
        } else {
            miMarcador.setPosition(Mapas.aLatLng(u));
        }
        if (!camaraCentrada) {
            camaraCentrada = true;
            mapa.animateCamera(CameraUpdateFactory.newLatLngZoom(Mapas.aLatLng(u), Mapas.ZOOM_CALLE));
        }
    }

    /** Pinta el estado real del taxi según Firestore. */
    private void mostrarTaxi(Recurso<Taxi> recurso) {
        if (recurso == null) return;
        Taxi taxi = recurso.getEstado() == Recurso.Estado.EXITO ? recurso.getDatos() : null;
        EstadoTaxi estado = taxi != null ? taxi.getEstado() : EstadoTaxi.FUERA_DE_SERVICIO;

        actualizandoSwitch = true;
        servicioSwitch.setChecked(estado != EstadoTaxi.FUERA_DE_SERVICIO);
        actualizandoSwitch = false;
        // Con un viaje en marcha no se puede salir de servicio
        servicioSwitch.setEnabled(estado == EstadoTaxi.LIBRE || estado == EstadoTaxi.FUERA_DE_SERVICIO);

        int texto, detalle, color;
        switch (estado) {
            case LIBRE:
                texto = R.string.estado_libre; detalle = R.string.detalle_libre; color = R.color.estado_libre;
                break;
            case OFRECIDO:
                texto = R.string.estado_ofrecido; detalle = R.string.detalle_ofrecido; color = R.color.taxi_amarillo;
                break;
            case OCUPADO:
                texto = R.string.estado_ocupado; detalle = R.string.detalle_ocupado; color = R.color.estado_ocupado;
                break;
            default:
                texto = R.string.estado_fuera_servicio; detalle = R.string.detalle_fuera_servicio;
                color = R.color.estado_fuera_servicio;
                break;
        }
        estadoTexto.setText(texto);
        detalleTexto.setText(detalle);
        indicador.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, color)));
        if (recurso.getEstado() == Recurso.Estado.ERROR) {
            Snackbar.make(servicioSwitch, recurso.getMensaje(), Snackbar.LENGTH_LONG).show();
        }
        // Con un viaje aceptado, acceso directo a su pantalla (y se abre solo una vez)
        String viajeId = estado == EstadoTaxi.OCUPADO && taxi != null ? taxi.getViajeActualId() : null;
        verViajeButton.setVisibility(viajeId != null ? View.VISIBLE : View.GONE);
        if (viajeId != null) {
            verViajeButton.setOnClickListener(v -> abrirViaje(viajeId));
            if (!viajeId.equals(viajeAbierto)) abrirViaje(viajeId);
        }
    }

    /** Característica 7: el servidor nos ofrece un viaje → diálogo con cuenta atrás. */
    private void mostrarOferta(Recurso<List<Viaje>> recurso) {
        Viaje oferta = recurso != null && recurso.getEstado() == Recurso.Estado.EXITO
                ? recurso.getDatos().get(0) : null;
        if (oferta == null) {
            // La oferta desapareció (aceptada, rechazada, caducada o cancelada)
            if (dialogoOferta != null) dialogoOferta.cerrar();
            dialogoOferta = null;
            return;
        }
        if (dialogoOferta != null && oferta.getId().equals(dialogoOferta.getViajeId())) return;
        if (dialogoOferta != null) dialogoOferta.cerrar();
        dialogoOferta = new DialogoOferta(this, oferta, viewModel.getMiUbicacion().getValue(),
                new DialogoOferta.Respuesta() {
                    @Override
                    public void aceptar(Viaje viaje) {
                        viewModel.aceptar(viaje, perfil);
                    }

                    @Override
                    public void rechazar(Viaje viaje) {
                        viewModel.rechazar(viaje);
                    }
                });
        dialogoOferta.mostrar();
    }

    private void mostrarAceptacion(Recurso<String> recurso) {
        if (recurso == null) return;
        progreso.setVisibility(recurso.estaCargando() ? View.VISIBLE : View.GONE);
        if (recurso.getEstado() == Recurso.Estado.EXITO) {
            abrirViaje(recurso.getDatos());
            viewModel.aceptacionAtendida();
        } else if (recurso.getEstado() == Recurso.Estado.ERROR) {
            Snackbar.make(servicioSwitch, R.string.oferta_no_disponible, Snackbar.LENGTH_LONG).show();
            viewModel.aceptacionAtendida();
        }
    }

    /** Sesión 1: el id del viaje se pasa como extra del Intent. */
    private void abrirViaje(String viajeId) {
        viajeAbierto = viajeId;
        Intent intent = new Intent(this, ViajeActivity.class);
        intent.putExtra(Constantes.EXTRA_VIAJE_ID, viajeId);
        startActivity(intent);
    }

    private void mostrarOperacion(Recurso<Boolean> recurso) {
        boolean cargando = recurso != null && recurso.estaCargando();
        progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
        if (recurso != null && recurso.getEstado() == Recurso.Estado.ERROR) {
            // Devolver el interruptor a su estado real
            actualizandoSwitch = true;
            servicioSwitch.setChecked(viewModel.estaEnServicio());
            actualizandoSwitch = false;
            Snackbar.make(servicioSwitch, recurso.getMensaje(), Snackbar.LENGTH_LONG).show();
            viewModel.errorMostrado();
        }
    }

    @Override
    protected com.google.android.gms.tasks.Task<Void> antesDeCerrarSesion() {
        return viewModel.salirDeServicioAlCerrarSesion();
    }
}
