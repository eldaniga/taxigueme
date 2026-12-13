package com.example.taxigueme.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.taxigueme.R;
import com.example.taxigueme.model.EntradaHistorial;
import com.example.taxigueme.model.Viaje;
import com.example.taxigueme.repository.AuthRepository;
import com.example.taxigueme.repository.ConsultaLiveData;
import com.example.taxigueme.repository.HistorialDb;
import com.example.taxigueme.repository.ViajeRepository;
import com.example.taxigueme.util.Recurso;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Historial de viajes (característica 10).
 *
 * <ol>
 *   <li>Muestra al instante la copia local de SQLite (si la hay).</li>
 *   <li>Escucha la consulta de Firestore; cuando llega, la muestra y actualiza la
 *       copia local.</li>
 *   <li>Si Firestore falla (p. ej. sin conexión), se queda con la copia local y lo
 *       indica; si tampoco hay copia, muestra el error.</li>
 * </ol>
 * SQLite se usa en un hilo aparte: como avisa la sesión 4, las consultas a la base
 * de datos no deben bloquear el hilo de la interfaz.
 */
public class HistorialViewModel extends AndroidViewModel {

    private final ExecutorService hilo = Executors.newSingleThreadExecutor();
    private final HistorialDb db;
    private final String uid;
    private final MediatorLiveData<Recurso<List<EntradaHistorial>>> historial = new MediatorLiveData<>();
    private final MutableLiveData<Boolean> desdeCopiaLocal = new MutableLiveData<>(false);
    private boolean iniciado;

    public HistorialViewModel(@NonNull Application app) {
        super(app);
        db = new HistorialDb(app);
        uid = new AuthRepository().uidActual();
    }

    public LiveData<Recurso<List<EntradaHistorial>>> getHistorial() { return historial; }
    /** true si lo que se ve es la copia guardada en el móvil, no la del servidor. */
    public LiveData<Boolean> getDesdeCopiaLocal() { return desdeCopiaLocal; }

    public void iniciar(boolean comoTaxista) {
        if (iniciado || uid == null) return;
        iniciado = true;
        historial.setValue(Recurso.cargando());
        hilo.execute(() -> {
            List<EntradaHistorial> local = db.leer(uid);
            if (!local.isEmpty()) {
                Recurso<List<EntradaHistorial>> actual = historial.getValue();
                if (actual == null || actual.estaCargando()) {
                    desdeCopiaLocal.postValue(true);
                    historial.postValue(Recurso.exito(local));
                }
            }
        });
        ConsultaLiveData<Viaje> remoto = new ViajeRepository().escucharHistorial(uid, comoTaxista);
        historial.addSource(remoto, this::recibirRemoto);
    }

    private void recibirRemoto(Recurso<List<Viaje>> r) {
        if (r == null || r.estaCargando()) return;
        switch (r.getEstado()) {
            case EXITO:
                List<EntradaHistorial> entradas = new ArrayList<>();
                for (Viaje v : r.getDatos()) entradas.add(EntradaHistorial.desde(v, uid));
                desdeCopiaLocal.setValue(false);
                historial.setValue(Recurso.exito(entradas));
                hilo.execute(() -> db.guardar(uid, entradas));
                break;
            case VACIO:
                desdeCopiaLocal.setValue(false);
                historial.setValue(Recurso.vacio(R.string.historial_vacio));
                break;
            default: // ERROR: se intenta con la copia local
                int mensaje = r.getMensaje();
                hilo.execute(() -> {
                    List<EntradaHistorial> local = db.leer(uid);
                    if (local.isEmpty()) {
                        historial.postValue(Recurso.error(mensaje));
                    } else {
                        desdeCopiaLocal.postValue(true);
                        historial.postValue(Recurso.exito(local));
                    }
                });
                break;
        }
    }

    @Override
    protected void onCleared() {
        hilo.shutdown();
        db.close();
    }
}
