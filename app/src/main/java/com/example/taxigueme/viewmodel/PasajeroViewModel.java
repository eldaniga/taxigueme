package com.example.taxigueme.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.example.taxigueme.R;
import com.example.taxigueme.model.SelectorTaxis;
import com.example.taxigueme.model.Taxi;
import com.example.taxigueme.model.TaxiCercano;
import com.example.taxigueme.model.Ubicacion;
import com.example.taxigueme.repository.ConsultaLiveData;
import com.example.taxigueme.repository.GpsLiveData;
import com.example.taxigueme.repository.TaxiRepository;
import com.example.taxigueme.util.Constantes;
import com.example.taxigueme.util.Recurso;

import java.util.Date;
import java.util.List;

/**
 * Lógica de la interfaz del pasajero.
 *
 * <p>Combina dos fuentes en tiempo real con un MediatorLiveData: la posición del
 * GPS y los taxis libres de Firestore. Cada vez que cambia cualquiera de las dos,
 * recalcula qué taxis están cerca y en qué orden (característica 2).</p>
 */
public class PasajeroViewModel extends AndroidViewModel {

    private final GpsLiveData gps;
    private final ConsultaLiveData<Taxi> taxisLibres;
    private final MediatorLiveData<Recurso<List<TaxiCercano>>> taxisCercanos = new MediatorLiveData<>();

    public PasajeroViewModel(@NonNull Application app) {
        super(app);
        gps = new GpsLiveData(app);
        taxisLibres = new TaxiRepository().escucharTaxisLibres();
        taxisCercanos.addSource(gps, u -> recalcular());
        taxisCercanos.addSource(taxisLibres, r -> recalcular());
    }

    public GpsLiveData getGps() { return gps; }
    public LiveData<Ubicacion> getMiUbicacion() { return gps; }
    public LiveData<GpsLiveData.Estado> getEstadoGps() { return gps.getEstado(); }
    /** Taxis libres en el radio, del más cercano al más lejano. */
    public LiveData<Recurso<List<TaxiCercano>>> getTaxisCercanos() { return taxisCercanos; }

    private void recalcular() {
        Recurso<List<Taxi>> taxis = taxisLibres.getValue();
        Ubicacion yo = gps.getValue();
        if (taxis == null || taxis.estaCargando()) {
            taxisCercanos.setValue(Recurso.cargando());
        } else if (taxis.getEstado() == Recurso.Estado.ERROR) {
            taxisCercanos.setValue(Recurso.error(taxis.getMensaje()));
        } else if (yo == null) {
            taxisCercanos.setValue(Recurso.cargando()); // sin posición no se puede medir la distancia
        } else {
            List<TaxiCercano> cerca = SelectorTaxis.ordenar(taxis.getDatos(), yo,
                    Constantes.RADIO_TAXIS_CERCANOS_M, null, new Date());
            taxisCercanos.setValue(cerca.isEmpty()
                    ? Recurso.vacio(R.string.sin_taxis_cerca) : Recurso.exito(cerca));
        }
    }
}
