package com.example.taxigueme.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.taxigueme.model.Ubicacion;
import com.example.taxigueme.repository.GpsLiveData;

/**
 * Lógica de la interfaz del pasajero. Se irá ampliando: taxis cercanos (commit 11),
 * solicitud de viaje (commit 12)...
 */
public class PasajeroViewModel extends AndroidViewModel {

    private final GpsLiveData gps;

    public PasajeroViewModel(@NonNull Application app) {
        super(app);
        gps = new GpsLiveData(app);
    }

    public GpsLiveData getGps() { return gps; }
    public LiveData<Ubicacion> getMiUbicacion() { return gps; }
    public LiveData<GpsLiveData.Estado> getEstadoGps() { return gps.getEstado(); }
}
