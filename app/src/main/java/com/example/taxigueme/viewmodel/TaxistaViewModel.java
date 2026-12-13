package com.example.taxigueme.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.taxigueme.model.Ubicacion;
import com.example.taxigueme.repository.GpsLiveData;

/**
 * Lógica del panel del taxista. Se irá ampliando: servicio y publicación de la
 * posición (commit 10), ofertas de viaje (commit 14)...
 */
public class TaxistaViewModel extends AndroidViewModel {

    private final GpsLiveData gps;

    public TaxistaViewModel(@NonNull Application app) {
        super(app);
        gps = new GpsLiveData(app);
    }

    public GpsLiveData getGps() { return gps; }
    public LiveData<Ubicacion> getMiUbicacion() { return gps; }
    public LiveData<GpsLiveData.Estado> getEstadoGps() { return gps.getEstado(); }
}
