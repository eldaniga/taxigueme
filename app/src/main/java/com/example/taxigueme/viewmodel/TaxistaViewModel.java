package com.example.taxigueme.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.taxigueme.R;
import com.example.taxigueme.model.EstadoTaxi;
import com.example.taxigueme.model.Taxi;
import com.example.taxigueme.model.Ubicacion;
import com.example.taxigueme.model.Usuario;
import com.example.taxigueme.model.Viaje;
import com.example.taxigueme.repository.AuthRepository;
import com.example.taxigueme.repository.DocumentoLiveData;
import com.example.taxigueme.repository.ErroresFirebase;
import com.example.taxigueme.repository.GpsLiveData;
import com.example.taxigueme.repository.TaxiRepository;
import com.example.taxigueme.repository.ViajeRepository;
import com.example.taxigueme.util.Recurso;

import java.util.List;

/**
 * Lógica del panel del taxista (característica 7): ponerse en servicio o fuera de
 * servicio y publicar la posición en Firestore para que lo vean los pasajeros y
 * la asignación automática.
 */
public class TaxistaViewModel extends AndroidViewModel {

    /** No se escribe en Firestore por cada metro: solo si se ha movido 10 m... */
    private static final double DISTANCIA_MIN_PUBLICAR_M = 10;
    /** ...o si han pasado 15 s desde la última publicación. */
    private static final long INTERVALO_MIN_PUBLICAR_MS = 15_000;

    private final GpsLiveData gps;
    private final TaxiRepository taxis;
    private final String uid;
    private final DocumentoLiveData<Taxi> miTaxi;
    private final MutableLiveData<Recurso<Boolean>> operacion = new MutableLiveData<>();
    private final ViajeRepository viajes = new ViajeRepository();
    private final LiveData<Recurso<List<Viaje>>> oferta;
    /** Resultado de aceptar: EXITO lleva el id del viaje aceptado. */
    private final MutableLiveData<Recurso<String>> aceptacion = new MutableLiveData<>();

    private Ubicacion ultimaPublicada;
    private long horaUltimaPublicacion;

    public TaxistaViewModel(@NonNull Application app) {
        super(app);
        gps = new GpsLiveData(app);
        taxis = new TaxiRepository();
        uid = new AuthRepository().uidActual();
        miTaxi = taxis.escucharTaxi(uid != null ? uid : "-");
        oferta = viajes.escucharOfertaPara(uid != null ? uid : "-");
    }

    public GpsLiveData getGps() { return gps; }
    public LiveData<Ubicacion> getMiUbicacion() { return gps; }
    public LiveData<GpsLiveData.Estado> getEstadoGps() { return gps.getEstado(); }
    /** Estado del taxi en el servidor, en tiempo real. */
    public LiveData<Recurso<Taxi>> getMiTaxi() { return miTaxi; }
    /** Resultado de la última acción (entrar/salir de servicio). */
    public LiveData<Recurso<Boolean>> getOperacion() { return operacion; }

    /** Viaje que el servidor está ofreciendo a este taxista (lista de 0 o 1). */
    public LiveData<Recurso<List<Viaje>>> getOferta() { return oferta; }
    public LiveData<Recurso<String>> getAceptacion() { return aceptacion; }

    /** Característica 7: aceptar la solicitud recibida. */
    public void aceptar(Viaje viaje, Usuario perfil) {
        if (uid == null || perfil == null || viaje == null) return;
        if (aceptacion.getValue() != null && aceptacion.getValue().estaCargando()) return;
        aceptacion.setValue(Recurso.cargando());
        viajes.aceptarOferta(viaje.getId(), uid, perfil)
                .addOnSuccessListener(n -> aceptacion.setValue(Recurso.exito(viaje.getId())))
                .addOnFailureListener(e -> aceptacion.setValue(Recurso.error(ErroresFirebase.mensaje(e))));
    }

    /** Característica 7: rechazar (también se usa cuando se agota la cuenta atrás). */
    public void rechazar(Viaje viaje) {
        if (uid == null || viaje == null) return;
        viajes.rechazarOferta(viaje.getId(), uid);
    }

    public void aceptacionAtendida() {
        aceptacion.setValue(null);
    }

    public boolean estaEnServicio() {
        Taxi taxi = taxiActual();
        return taxi != null && taxi.getEstado() != EstadoTaxi.FUERA_DE_SERVICIO;
    }

    public void cambiarServicio(boolean enServicio, Usuario perfil) {
        if (uid == null || perfil == null) return;
        if (operacion.getValue() != null && operacion.getValue().estaCargando()) return;
        if (enServicio) {
            Ubicacion aqui = gps.getValue();
            if (aqui == null) {
                operacion.setValue(Recurso.error(R.string.error_sin_posicion));
                return;
            }
            operacion.setValue(Recurso.cargando());
            taxis.ponerEnServicio(uid, perfil, aqui)
                    .addOnSuccessListener(n -> {
                        marcarPublicada(aqui);
                        operacion.setValue(Recurso.exito(true));
                    })
                    .addOnFailureListener(e -> operacion.setValue(Recurso.error(ErroresFirebase.mensaje(e))));
        } else {
            Taxi taxi = taxiActual();
            if (taxi != null && (taxi.getEstado() == EstadoTaxi.OCUPADO || taxi.getEstado() == EstadoTaxi.OFRECIDO)) {
                operacion.setValue(Recurso.error(R.string.error_salir_con_viaje));
                return;
            }
            operacion.setValue(Recurso.cargando());
            taxis.ponerFueraDeServicio(uid)
                    .addOnSuccessListener(n -> operacion.setValue(Recurso.exito(false)))
                    .addOnFailureListener(e -> operacion.setValue(Recurso.error(ErroresFirebase.mensaje(e))));
        }
    }

    public void errorMostrado() {
        Recurso<Boolean> r = operacion.getValue();
        if (r != null && r.getEstado() == Recurso.Estado.ERROR) operacion.setValue(null);
    }

    /**
     * Llamado con cada posición del GPS. Si está en servicio, publica la posición
     * en Firestore, limitando la frecuencia para no gastar datos ni escrituras.
     */
    public void posicionRecibida(Ubicacion aqui) {
        if (uid == null || aqui == null || !estaEnServicio()) return;
        long ahora = System.currentTimeMillis();
        boolean seHaMovido = ultimaPublicada == null
                || ultimaPublicada.distanciaMetrosA(aqui) >= DISTANCIA_MIN_PUBLICAR_M;
        boolean haPasadoTiempo = ahora - horaUltimaPublicacion >= INTERVALO_MIN_PUBLICAR_MS;
        if (!seHaMovido && !haPasadoTiempo) return;
        marcarPublicada(aqui);
        taxis.actualizarPosicion(uid, aqui);
    }

    /** Señal periódica para que el servidor sepa que el taxi sigue conectado aunque no se mueva. */
    public void latido() {
        if (uid != null && estaEnServicio()) taxis.latido(uid);
    }

    /** Al cerrar sesión, el taxi deja de estar disponible. */
    public void salirDeServicioAlCerrarSesion() {
        Taxi taxi = taxiActual();
        if (uid != null && taxi != null && taxi.getEstado() == EstadoTaxi.LIBRE) {
            taxis.ponerFueraDeServicio(uid);
        }
    }

    private void marcarPublicada(Ubicacion u) {
        ultimaPublicada = u;
        horaUltimaPublicacion = System.currentTimeMillis();
    }

    private Taxi taxiActual() {
        Recurso<Taxi> r = miTaxi.getValue();
        return r != null && r.getEstado() == Recurso.Estado.EXITO ? r.getDatos() : null;
    }
}
