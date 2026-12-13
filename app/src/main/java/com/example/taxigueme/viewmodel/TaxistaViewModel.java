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
import com.example.taxigueme.repository.ConexionLiveData;
import com.example.taxigueme.repository.DocumentoLiveData;
import com.example.taxigueme.repository.ErroresFirebase;
import com.example.taxigueme.repository.GpsLiveData;
import com.example.taxigueme.repository.PublicadorPosicion;
import com.example.taxigueme.repository.TaxiRepository;
import com.example.taxigueme.repository.ViajeRepository;
import com.example.taxigueme.util.Recurso;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

import java.util.List;

/**
 * Lógica del panel del taxista (característica 7): ponerse en servicio o fuera de
 * servicio y publicar la posición en Firestore para que lo vean los pasajeros y
 * la asignación automática.
 */
public class TaxistaViewModel extends AndroidViewModel {

    private final GpsLiveData gps;
    private final TaxiRepository taxis;
    private final String uid;
    private final DocumentoLiveData<Taxi> miTaxi;
    private final MutableLiveData<Recurso<Boolean>> operacion = new MutableLiveData<>();
    private final ViajeRepository viajes = new ViajeRepository();
    private final LiveData<Recurso<List<Viaje>>> oferta;
    /** Resultado de aceptar: EXITO lleva el id del viaje aceptado. */
    private final MutableLiveData<Recurso<String>> aceptacion = new MutableLiveData<>();

    private final PublicadorPosicion publicador;
    private final ConexionLiveData conexion;

    public TaxistaViewModel(@NonNull Application app) {
        super(app);
        gps = new GpsLiveData(app);
        taxis = new TaxiRepository();
        uid = new AuthRepository().uidActual();
        miTaxi = taxis.escucharTaxi(uid != null ? uid : "-");
        publicador = new PublicadorPosicion(taxis, uid);
        conexion = ConexionLiveData.getInstancia(app);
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
        if (!conexion.hayConexion()) { // la transacción necesita al servidor
            aceptacion.setValue(Recurso.error(R.string.error_sin_conexion));
            return;
        }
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
        // Sin red el servidor no podría ofrecerle viajes: mejor avisar que fingir que está libre
        if (!conexion.hayConexion()) {
            operacion.setValue(Recurso.error(R.string.error_servicio_sin_conexion));
            return;
        }
        if (enServicio) {
            Ubicacion aqui = gps.getValue();
            if (aqui == null) {
                operacion.setValue(Recurso.error(R.string.error_sin_posicion));
                return;
            }
            operacion.setValue(Recurso.cargando());
            taxis.ponerEnServicio(uid, perfil, aqui)
                    .addOnSuccessListener(n -> {
                        publicador.marcar(aqui);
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
        if (estaEnServicio()) publicador.publicar(aqui);
    }

    /** Señal periódica para que el servidor sepa que el taxi sigue conectado aunque no se mueva. */
    public void latido() {
        if (uid != null && estaEnServicio()) taxis.latido(uid);
    }

    /** Al cerrar sesión, el taxi deja de estar disponible. */
    public Task<Void> salirDeServicioAlCerrarSesion() {
        Taxi taxi = taxiActual();
        if (uid != null && taxi != null && taxi.getEstado() == EstadoTaxi.LIBRE) {
            return taxis.ponerFueraDeServicio(uid);
        }
        return Tasks.forResult(null);
    }

    private Taxi taxiActual() {
        Recurso<Taxi> r = miTaxi.getValue();
        return r != null && r.getEstado() == Recurso.Estado.EXITO ? r.getDatos() : null;
    }
}
