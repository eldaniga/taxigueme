package com.example.taxigueme.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import com.example.taxigueme.model.EstadoViaje;
import com.example.taxigueme.model.Viaje;
import com.example.taxigueme.repository.AuthRepository;
import com.example.taxigueme.repository.ErroresFirebase;
import com.example.taxigueme.repository.ViajeRepository;
import com.example.taxigueme.util.Recurso;

/**
 * Lógica de la pantalla de un viaje, compartida por pasajero y taxista.
 *
 * <p>El documento viajes/{id} se escucha en tiempo real: cualquier cambio de estado
 * hecho por el otro móvil o por el servidor aparece aquí al instante
 * (característica 8).</p>
 */
public class ViajeViewModel extends ViewModel {

    private final ViajeRepository viajes = new ViajeRepository();
    private final String uid = new AuthRepository().uidActual();
    private final MutableLiveData<String> viajeId = new MutableLiveData<>();
    private final LiveData<Recurso<Viaje>> viaje =
            Transformations.switchMap(viajeId, viajes::escuchar);
    private final MutableLiveData<Recurso<Boolean>> operacion = new MutableLiveData<>();

    /** Se llama con el id recibido en el Intent (sesión 1). */
    public void iniciar(String id) {
        if (id != null && !id.equals(viajeId.getValue())) viajeId.setValue(id);
    }

    public LiveData<Recurso<Viaje>> getViaje() { return viaje; }
    public LiveData<Recurso<Boolean>> getOperacion() { return operacion; }

    public String getUid() { return uid; }

    public Viaje viajeActual() {
        Recurso<Viaje> r = viaje.getValue();
        return r != null && r.getEstado() == Recurso.Estado.EXITO ? r.getDatos() : null;
    }

    /** El pasajero cancela; solo antes de empezar el trayecto (lo validan también las reglas). */
    public void cancelar() {
        Viaje actual = viajeActual();
        if (actual == null || !actual.getEstado().puedePasarA(EstadoViaje.CANCELADO)) return;
        operacion.setValue(Recurso.cargando());
        viajes.cancelar(actual.getId())
                .addOnSuccessListener(n -> operacion.setValue(Recurso.exito(true)))
                .addOnFailureListener(e -> operacion.setValue(Recurso.error(ErroresFirebase.mensaje(e))));
    }

    public void operacionAtendida() {
        operacion.setValue(null);
    }
}
