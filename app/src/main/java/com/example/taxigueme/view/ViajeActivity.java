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
import com.example.taxigueme.model.EstadoViaje;
import com.example.taxigueme.model.Taxi;
import com.example.taxigueme.model.TaxiCercano;
import com.example.taxigueme.model.Ubicacion;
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
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

/**
 * VISTA de un viaje. Recibe el id por Intent (sesión 1) y muestra en tiempo real
 * el estado del documento viajes/{id}.
 */
public class ViajeActivity extends SesionActivity implements OnMapReadyCallback {

    protected ViajeViewModel viewModel;
    protected GoogleMap mapa;
    private boolean rutaDibujada;

    private Marker marcadorTaxi;
    /** Estado para el que ya se encuadró la cámara (se reencuadra al cambiar de fase). */
    private EstadoViaje encuadreHecho;

    protected TextView estadoTexto, detalleTexto, resumenTexto, pasoTexto, seguimientoTexto;
    protected LinearProgressIndicator pasos;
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
        pasoTexto = findViewById(R.id.pasoTextView);
        seguimientoTexto = findViewById(R.id.seguimientoTextView);
        pasos = findViewById(R.id.pasosIndicador);
        progreso = findViewById(R.id.progreso);
        accionPrincipal = findViewById(R.id.accionPrincipalButton);
        accionSecundaria = findViewById(R.id.accionSecundariaButton);

        viewModel = new ViewModelProvider(this).get(ViajeViewModel.class);
        viewModel.iniciar(viajeId);
        viewModel.getViaje().observe(this, this::mostrarViaje);
        // Característica 6: posición del taxi asignado en tiempo real
        viewModel.getTaxiAsignado().observe(this, this::mostrarTaxi);
        // El taxista sigue publicando su posición mientras atiende el viaje
        viewModel.getMiUbicacion().observe(this, viewModel::posicionDelTaxista);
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

    /**
     * Mueve el marcador del taxi (con animación) y calcula cuánto le falta: hasta
     * la recogida si está ACEPTADO, hasta el destino si está EN_CURSO.
     */
    private void mostrarTaxi(Recurso<Taxi> recurso) {
        Viaje viaje = viewModel.viajeActual();
        Taxi taxi = recurso != null && recurso.getEstado() == Recurso.Estado.EXITO ? recurso.getDatos() : null;
        boolean seguir = viaje != null && viaje.getEstado().tieneTaxiAsignado()
                && taxi != null && taxi.getUbicacion() != null;
        seguimientoTexto.setVisibility(seguir ? View.VISIBLE : View.GONE);
        if (!seguir) {
            if (marcadorTaxi != null) marcadorTaxi.remove();
            marcadorTaxi = null;
            return;
        }
        Ubicacion objetivo = viaje.getEstado() == EstadoViaje.ACEPTADO ? viaje.getOrigen() : viaje.getDestino();
        double metros = taxi.getUbicacion().distanciaMetrosA(objetivo);
        int minutos = new TaxiCercano(taxi, metros).minutosEstimados(Constantes.VELOCIDAD_MEDIA_KMH);
        seguimientoTexto.setText(getString(viaje.getEstado() == EstadoViaje.ACEPTADO
                ? R.string.llega_en : R.string.destino_en, minutos, Formato.distancia(metros)));

        if (mapa == null) return;
        LatLng punto = Mapas.aLatLng(taxi.getUbicacion());
        if (marcadorTaxi == null) {
            marcadorTaxi = mapa.addMarker(new MarkerOptions().position(punto)
                    .title(texto(viaje.getTaxistaMatricula()))
                    .icon(Mapas.icono(this, R.drawable.ic_taxi, R.color.taxi_amarillo, R.color.taxi_negro))
                    .anchor(0.5f, 0.5f)
                    .zIndex(3f));
        } else {
            MarcadorAnimado.mover(marcadorTaxi, punto);
        }
        // Encuadrar taxi + objetivo al cambiar de fase o si el taxi se sale de la vista
        boolean fuera = !mapa.getProjection().getVisibleRegion().latLngBounds.contains(punto);
        if (encuadreHecho != viaje.getEstado() || fuera) {
            encuadreHecho = viaje.getEstado();
            encuadrar(punto, Mapas.aLatLng(objetivo));
        }
    }

    private void encuadrar(LatLng a, LatLng b) {
        LatLngBounds zona = new LatLngBounds.Builder().include(a).include(b).build();
        int margen = Math.round(80 * getResources().getDisplayMetrics().density);
        try {
            mapa.animateCamera(CameraUpdateFactory.newLatLngBounds(zona, margen));
        } catch (IllegalStateException e) {
            // El mapa aún no tiene tamaño: se encuadrará en la siguiente actualización
            encuadreHecho = null;
        }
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
        if (recurso.isPendienteDeEnviar()) {
            // Característica 9: la solicitud/cambio está guardado en el móvil y se enviará solo
            detalle(getString(R.string.pendiente_de_enviar));
        }
        mostrarTaxi(viewModel.getTaxiAsignado().getValue());
    }

    /**
     * Característica 8: cada estado se refleja al instante en los dos móviles.
     * El mismo documento se pinta distinto según quién lo mira.
     */
    protected void mostrarEstado(Viaje viaje) {
        accionPrincipal.setVisibility(View.GONE);
        accionSecundaria.setVisibility(View.GONE);
        mostrarPaso(viaje.getEstado());
        if (viewModel.soyElTaxista(viaje)) mostrarComoTaxista(viaje);
        else mostrarComoPasajero(viaje);
    }

    private void mostrarComoPasajero(Viaje viaje) {
        switch (viaje.getEstado()) {
            case SOLICITADO:
                pintar(true, R.string.buscando_taxi, viaje.getTaxistaOfrecidoId() != null
                        ? R.string.ofreciendo_a_taxista : R.string.buscando_taxi_detalle);
                mostrarAccion(accionSecundaria, R.string.cancelar_viaje, v -> confirmarCancelar());
                break;
            case ACEPTADO:
                pintar(false, R.string.taxi_en_camino, 0);
                detalle(getString(R.string.taxi_asignado, texto(viaje.getTaxistaNombre()),
                        texto(viaje.getTaxistaMatricula())));
                mostrarAccion(accionSecundaria, R.string.cancelar_viaje, v -> confirmarCancelar());
                break;
            case EN_CURSO:
                pintar(false, R.string.en_viaje, R.string.en_viaje_detalle);
                break;
            case FINALIZADO:
                pintar(false, R.string.viaje_finalizado, 0);
                detalle(getString(R.string.precio_final, Formato.precio(viaje.getPrecioEstimado())));
                mostrarAccion(accionPrincipal, R.string.volver, v -> finish());
                break;
            case SIN_TAXIS:
                pintar(false, R.string.sin_taxis_titulo, R.string.sin_taxis_detalle);
                mostrarAccion(accionPrincipal, R.string.volver, v -> finish());
                break;
            case CANCELADO:
                pintar(false, R.string.viaje_cancelado, 0);
                mostrarAccion(accionPrincipal, R.string.volver, v -> finish());
                break;
        }
    }

    private void mostrarComoTaxista(Viaje viaje) {
        String pasajero = texto(viaje.getPasajeroNombre());
        switch (viaje.getEstado()) {
            case ACEPTADO:
                pintar(false, R.string.ve_a_recoger, 0);
                detalle(getString(R.string.recoger_a, pasajero));
                mostrarAccion(accionPrincipal, R.string.pasajero_recogido, v -> viewModel.iniciarTrayecto());
                break;
            case EN_CURSO:
                pintar(false, R.string.llevando_pasajero, 0);
                detalle(getString(R.string.llevar_a_destino, pasajero));
                mostrarAccion(accionPrincipal, R.string.finalizar_viaje, v -> confirmarFinalizar());
                break;
            case FINALIZADO:
                pintar(false, R.string.viaje_finalizado, 0);
                detalle(getString(R.string.precio_final, Formato.precio(viaje.getPrecioEstimado())));
                mostrarAccion(accionPrincipal, R.string.volver_al_panel, v -> finish());
                break;
            case CANCELADO:
                pintar(false, R.string.viaje_cancelado, R.string.cancelado_por_pasajero);
                mostrarAccion(accionPrincipal, R.string.volver_al_panel, v -> finish());
                break;
            default:
                pintar(true, R.string.cargando, 0);
                break;
        }
    }

    /** Barra de pasos: 1 solicitado, 2 aceptado, 3 en curso, 4 finalizado. */
    private void mostrarPaso(com.example.taxigueme.model.EstadoViaje estado) {
        int paso;
        switch (estado) {
            case SOLICITADO: paso = 1; break;
            case ACEPTADO: paso = 2; break;
            case EN_CURSO: paso = 3; break;
            case FINALIZADO: paso = 4; break;
            default: paso = 0; break;
        }
        boolean visible = paso > 0;
        pasos.setVisibility(visible ? View.VISIBLE : View.GONE);
        pasoTexto.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) {
            pasos.setProgressCompat(paso, true); // animado
            pasoTexto.setText(getString(R.string.paso_de, paso, 4));
        }
    }

    private void detalle(String texto) {
        detalleTexto.setVisibility(View.VISIBLE);
        detalleTexto.setText(texto);
    }

    private static String texto(String valor) {
        return valor != null ? valor : "";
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

    private void confirmarFinalizar() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.finalizar_viaje)
                .setMessage(R.string.confirmar_finalizar)
                .setNegativeButton(R.string.no, null)
                .setPositiveButton(R.string.finalizar_viaje, (d, w) -> viewModel.finalizar())
                .show();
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
