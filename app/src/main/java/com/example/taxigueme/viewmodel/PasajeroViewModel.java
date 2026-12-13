package com.example.taxigueme.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.taxigueme.R;
import com.example.taxigueme.model.SelectorTaxis;
import com.example.taxigueme.model.Tarifa;
import com.example.taxigueme.model.Taxi;
import com.example.taxigueme.model.TaxiCercano;
import com.example.taxigueme.model.Ubicacion;
import com.example.taxigueme.model.Usuario;
import com.example.taxigueme.model.Viaje;
import com.example.taxigueme.repository.AuthRepository;
import com.example.taxigueme.repository.ConsultaLiveData;
import com.example.taxigueme.repository.GpsLiveData;
import com.example.taxigueme.repository.TaxiRepository;
import com.example.taxigueme.repository.ViajeRepository;
import com.example.taxigueme.util.Constantes;
import com.example.taxigueme.util.Recurso;

import java.util.Date;
import java.util.List;

/**
 * Lógica de la interfaz del pasajero.
 *
 * <ul>
 *   <li>Taxis cercanos (característica 2): combina GPS y taxis libres con un
 *       MediatorLiveData y los recalcula cuando cambia cualquiera de los dos.</li>
 *   <li>Solicitud (característica 3): origen (por defecto, la posición del GPS) y
 *       destino elegidos en el mapa; distancia y precio estimado; envío.</li>
 * </ul>
 */
public class PasajeroViewModel extends AndroidViewModel {

    /** Qué punto se fija al tocar el mapa. */
    public enum ModoSeleccion { ORIGEN, DESTINO }

    private final GpsLiveData gps;
    private final ConsultaLiveData<Taxi> taxisLibres;
    private final ViajeRepository viajes = new ViajeRepository();
    private final String uid;
    private final MediatorLiveData<Recurso<List<TaxiCercano>>> taxisCercanos = new MediatorLiveData<>();

    private final MutableLiveData<ModoSeleccion> modo = new MutableLiveData<>(ModoSeleccion.DESTINO);
    private final MutableLiveData<Ubicacion> origenManual = new MutableLiveData<>();
    private final MediatorLiveData<Ubicacion> origen = new MediatorLiveData<>();
    private final MutableLiveData<Ubicacion> destino = new MutableLiveData<>();
    private final MutableLiveData<Recurso<String>> solicitud = new MutableLiveData<>();
    private final LiveData<Recurso<List<Viaje>>> viajeActivo;

    public PasajeroViewModel(@NonNull Application app) {
        super(app);
        gps = new GpsLiveData(app);
        taxisLibres = new TaxiRepository().escucharTaxisLibres();
        uid = new AuthRepository().uidActual();
        viajeActivo = viajes.escucharViajeActivoPasajero(uid != null ? uid : "-");

        taxisCercanos.addSource(gps, u -> recalcularTaxis());
        taxisCercanos.addSource(taxisLibres, r -> recalcularTaxis());
        // El origen es el elegido a mano o, si no hay ninguno, la posición del GPS
        origen.addSource(gps, u -> recalcularOrigen());
        origen.addSource(origenManual, u -> recalcularOrigen());
    }

    public GpsLiveData getGps() { return gps; }
    public LiveData<Ubicacion> getMiUbicacion() { return gps; }
    public LiveData<GpsLiveData.Estado> getEstadoGps() { return gps.getEstado(); }
    public LiveData<Recurso<List<TaxiCercano>>> getTaxisCercanos() { return taxisCercanos; }
    public LiveData<ModoSeleccion> getModo() { return modo; }
    public LiveData<Ubicacion> getOrigen() { return origen; }
    public LiveData<Ubicacion> getDestino() { return destino; }
    /** Resultado de pedir taxi: EXITO lleva el id del viaje creado. */
    public LiveData<Recurso<String>> getSolicitud() { return solicitud; }
    /** Viaje no terminado del pasajero (lista de 0 o 1 elementos). */
    public LiveData<Recurso<List<Viaje>>> getViajeActivo() { return viajeActivo; }

    public boolean origenEsMiPosicion() {
        return origenManual.getValue() == null;
    }

    public void cambiarModo(ModoSeleccion nuevo) {
        modo.setValue(nuevo);
    }

    /** El usuario ha tocado el mapa en {@code punto}. */
    public void puntoElegido(Ubicacion punto) {
        if (modo.getValue() == ModoSeleccion.ORIGEN) {
            origenManual.setValue(punto);
            modo.setValue(ModoSeleccion.DESTINO); // lo normal después es elegir el destino
        } else {
            destino.setValue(punto);
        }
    }

    public void usarMiPosicionComoOrigen() {
        origenManual.setValue(null);
    }

    public void limpiar() {
        origenManual.setValue(null);
        destino.setValue(null);
        modo.setValue(ModoSeleccion.DESTINO);
    }

    /** Distancia en línea recta entre origen y destino, o -1 si falta alguno. */
    public double distanciaMetros() {
        Ubicacion o = origen.getValue(), d = destino.getValue();
        return o != null && d != null ? o.distanciaMetrosA(d) : -1;
    }

    public double precioEstimado() {
        double m = distanciaMetros();
        return m < 0 ? 0 : Tarifa.estimar(m);
    }

    /** Característica 3: envía la solicitud "con un toque". */
    public void pedirTaxi(@Nullable Usuario perfil) {
        Ubicacion o = origen.getValue(), d = destino.getValue();
        if (uid == null || perfil == null) {
            solicitud.setValue(Recurso.error(R.string.error_sesion_caducada));
        } else if (o == null) {
            solicitud.setValue(Recurso.error(R.string.error_sin_origen));
        } else if (d == null) {
            solicitud.setValue(Recurso.error(R.string.error_sin_destino));
        } else if (o.distanciaMetrosA(d) < Constantes.DISTANCIA_MIN_VIAJE_M) {
            solicitud.setValue(Recurso.error(R.string.error_viaje_corto));
        } else {
            Viaje viaje = Viaje.nuevaSolicitud(uid, perfil.getNombre(), o, d);
            String id = viajes.crear(viaje).getId();
            limpiar();
            solicitud.setValue(Recurso.exito(id));
        }
    }

    public void solicitudAtendida() {
        solicitud.setValue(null);
    }

    private void recalcularOrigen() {
        Ubicacion manual = origenManual.getValue();
        origen.setValue(manual != null ? manual : gps.getValue());
    }

    private void recalcularTaxis() {
        Recurso<List<Taxi>> taxis = taxisLibres.getValue();
        Ubicacion yo = gps.getValue();
        if (taxis == null || taxis.estaCargando() || yo == null) {
            taxisCercanos.setValue(Recurso.cargando());
        } else if (taxis.getEstado() == Recurso.Estado.ERROR) {
            taxisCercanos.setValue(Recurso.error(taxis.getMensaje()));
        } else {
            List<TaxiCercano> cerca = SelectorTaxis.ordenar(taxis.getDatos(), yo,
                    Constantes.RADIO_TAXIS_CERCANOS_M, null, new Date());
            taxisCercanos.setValue(cerca.isEmpty()
                    ? Recurso.vacio(R.string.sin_taxis_cerca) : Recurso.exito(cerca));
        }
    }
}
