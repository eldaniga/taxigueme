package com.example.taxigueme.view;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.taxigueme.R;
import com.example.taxigueme.model.Viaje;
import com.example.taxigueme.util.Constantes;
import com.example.taxigueme.util.Formato;
import com.example.taxigueme.util.Recurso;
import com.example.taxigueme.viewmodel.ViajeViewModel;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

/**
 * VISTA de un viaje. Recibe el id por Intent (sesión 1) y muestra en tiempo real
 * el estado del documento viajes/{id}.
 */
public class ViajeActivity extends SesionActivity implements OnMapReadyCallback {

    protected ViajeViewModel viewModel;
    protected GoogleMap mapa;
    private boolean rutaDibujada;

    protected TextView estadoTexto, detalleTexto, resumenTexto;
    protected View progreso;
    protected Button accionPrincipal, accionSecundaria;

    @Override
    protected int layout() {
        return R.layout.activity_viaje;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        // Sesión 1: recuperar el extra; si falta, no hay nada que mostrar.
        String viajeId = getIntent().getStringExtra(Constantes.EXTRA_VIAJE_ID);
        if (viajeId == null) {
            finish();
            return;
        }
        ((com.google.android.material.appbar.MaterialToolbar) findViewById(R.id.barra))
                .setNavigationOnClickListener(v -> finish());
        estadoTexto = findViewById(R.id.estadoTextView);
        detalleTexto = findViewById(R.id.detalleTextView);
        resumenTexto = findViewById(R.id.resumenTextView);
        progreso = findViewById(R.id.progreso);
        accionPrincipal = findViewById(R.id.accionPrincipalButton);
        accionSecundaria = findViewById(R.id.accionSecundariaButton);

        viewModel = new ViewModelProvider(this).get(ViajeViewModel.class);
        viewModel.iniciar(viajeId);
        viewModel.getViaje().observe(this, this::mostrarViaje);
        viewModel.getOperacion().observe(this, r -> {
            if (r != null && r.getEstado() == Recurso.Estado.ERROR) {
                Snackbar.make(estadoTexto, r.getMensaje(), Snackbar.LENGTH_LONG).show();
            }
            if (r != null && !r.estaCargando()) viewModel.operacionAtendida();
        });

        SupportMapFragment fragment = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.mapa);
        if (fragment != null) fragment.getMapAsync(this);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mapa = googleMap;
        Mapas.configurar(this, mapa);
        mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(Mapas.POSICION_INICIAL, Mapas.ZOOM_CIUDAD));
        mapa.setOnMapLoadedCallback(() -> dibujarRuta(viewModel.viajeActual()));
    }

    /** Origen, destino y la línea recta que los une (sesión 8). */
    protected void dibujarRuta(Viaje viaje) {
        if (mapa == null || viaje == null || rutaDibujada) return;
        rutaDibujada = true;
        mapa.addMarker(new MarkerOptions().position(Mapas.aLatLng(viaje.getOrigen()))
                .title(getString(R.string.origen))
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));
        mapa.addMarker(new MarkerOptions().position(Mapas.aLatLng(viaje.getDestino()))
                .title(getString(R.string.destino))
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
        mapa.addPolyline(new PolylineOptions()
                .add(Mapas.aLatLng(viaje.getOrigen()), Mapas.aLatLng(viaje.getDestino()))
                .width(10f)
                .color(ContextCompat.getColor(this, R.color.ruta_viaje))
                .geodesic(true));
        LatLngBounds zona = new LatLngBounds.Builder()
                .include(Mapas.aLatLng(viaje.getOrigen()))
                .include(Mapas.aLatLng(viaje.getDestino()))
                .build();
        int margen = Math.round(64 * getResources().getDisplayMetrics().density);
        mapa.animateCamera(CameraUpdateFactory.newLatLngBounds(zona, margen));
    }

    private void mostrarViaje(Recurso<Viaje> recurso) {
        if (recurso == null) return;
        switch (recurso.getEstado()) {
            case CARGANDO:
                pintar(true, R.string.cargando, 0);
                return;
            case VACIO:
                pintar(false, R.string.viaje_no_encontrado, R.string.viaje_no_encontrado_detalle);
                mostrarAccion(accionPrincipal, R.string.volver, v -> finish());
                accionSecundaria.setVisibility(View.GONE);
                return;
            case ERROR:
                pintar(false, R.string.error_generico, recurso.getMensaje());
                return;
            default:
                break;
        }
        Viaje viaje = recurso.getDatos();
        resumenTexto.setText(getString(R.string.resumen_viaje,
                Formato.distancia(viaje.getDistanciaMetros()), Formato.precio(viaje.getPrecioEstimado())));
        if (mapa != null) dibujarRuta(viaje);
        mostrarEstado(viaje);
    }

    /** Texto y acciones según el estado del viaje (vista del pasajero). */
    protected void mostrarEstado(Viaje viaje) {
        accionPrincipal.setVisibility(View.GONE);
        accionSecundaria.setVisibility(View.GONE);
        switch (viaje.getEstado()) {
            case SOLICITADO:
                pintar(true, R.string.buscando_taxi, viaje.getTaxistaOfrecidoId() != null
                        ? R.string.ofreciendo_a_taxista : R.string.buscando_taxi_detalle);
                mostrarAccion(accionSecundaria, R.string.cancelar_viaje, v -> confirmarCancelar());
                break;
            case SIN_TAXIS:
                pintar(false, R.string.sin_taxis_titulo, R.string.sin_taxis_detalle);
                mostrarAccion(accionPrincipal, R.string.volver, v -> finish());
                break;
            case CANCELADO:
                pintar(false, R.string.viaje_cancelado, 0);
                mostrarAccion(accionPrincipal, R.string.volver, v -> finish());
                break;
            default:
                pintar(false, R.string.titulo_viaje, 0);
                break;
        }
    }

    protected void pintar(boolean cargando, @StringRes int titulo, @StringRes int detalle) {
        progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
        estadoTexto.setText(titulo);
        detalleTexto.setVisibility(detalle != 0 ? View.VISIBLE : View.GONE);
        if (detalle != 0) detalleTexto.setText(detalle);
    }

    protected void mostrarAccion(Button boton, @StringRes int texto, View.OnClickListener accion) {
        boton.setVisibility(View.VISIBLE);
        boton.setText(texto);
        boton.setOnClickListener(accion);
    }

    private void confirmarCancelar() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.cancelar_viaje)
                .setMessage(R.string.confirmar_cancelar_viaje)
                .setNegativeButton(R.string.no, null)
                .setPositiveButton(R.string.cancelar_viaje, (d, w) -> viewModel.cancelar())
                .show();
    }
}
