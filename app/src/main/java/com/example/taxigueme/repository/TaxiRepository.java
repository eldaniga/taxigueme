package com.example.taxigueme.repository;

import com.example.taxigueme.R;
import com.example.taxigueme.model.EstadoTaxi;
import com.example.taxigueme.model.Taxi;
import com.example.taxigueme.model.Ubicacion;
import com.example.taxigueme.model.Usuario;
import com.example.taxigueme.util.Constantes;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

/**
 * Taxis en Firestore, colección {@code taxis/{uid del taxista}}.
 *
 * <p>El taxista solo escribe su propio documento (servicio y posición). Los cambios a
 * OFRECIDO u OCUPADO los hace el servidor (Cloud Functions), nunca el móvil: así
 * ningún cliente puede quedarse dos viajes a la vez.</p>
 */
public class TaxiRepository {

    private final CollectionReference taxis;

    public TaxiRepository() {
        this(FirebaseFirestore.getInstance());
    }

    TaxiRepository(FirebaseFirestore db) {
        this.taxis = db.collection(Constantes.COL_TAXIS);
    }

    /**
     * Pasa a LIBRE con la posición actual. libreDesde toma la hora del SERVIDOR
     * (no la del móvil, que puede estar mal) porque es el criterio de desempate.
     * Se usa merge para no borrar campos que gestiona el servidor.
     */
    public Task<Void> ponerEnServicio(String uid, Usuario perfil, Ubicacion ubicacion) {
        Map<String, Object> datos = new HashMap<>();
        datos.put("nombre", perfil.getNombre());
        datos.put("matricula", perfil.getMatricula());
        datos.put("estado", EstadoTaxi.LIBRE.name());
        datos.put("ubicacion", ubicacion);
        datos.put("libreDesde", FieldValue.serverTimestamp());
        datos.put("actualizado", FieldValue.serverTimestamp());
        return taxis.document(uid).set(datos, SetOptions.merge());
    }

    public Task<Void> ponerFueraDeServicio(String uid) {
        return taxis.document(uid).update(
                "estado", EstadoTaxi.FUERA_DE_SERVICIO.name(),
                "actualizado", FieldValue.serverTimestamp());
    }

    /** update(): cambia solo estos campos, como el ejercicio "actualizar teléfono" de la S6. */
    public Task<Void> actualizarPosicion(String uid, Ubicacion ubicacion) {
        return taxis.document(uid).update(
                "ubicacion", ubicacion,
                "actualizado", FieldValue.serverTimestamp());
    }

    /** Señal de vida: el taxi sigue conectado aunque esté parado. */
    public Task<Void> latido(String uid) {
        return taxis.document(uid).update("actualizado", FieldValue.serverTimestamp());
    }

    /**
     * Taxis LIBRES en tiempo real. Firestore no filtra por distancia: el filtro por
     * radio y el orden se hacen después con SelectorTaxis (para una flota pequeña,
     * como la de este proyecto, es suficiente).
     */
    public ConsultaLiveData<Taxi> escucharTaxisLibres() {
        return new ConsultaLiveData<>(taxis.whereEqualTo("estado", EstadoTaxi.LIBRE.name()),
                Taxi.class, R.string.sin_taxis_cerca);
    }

    /** Documento del taxi en tiempo real (su estado lo puede cambiar el servidor). */
    public DocumentoLiveData<Taxi> escucharTaxi(String uid) {
        return new DocumentoLiveData<>(taxis.document(uid), Taxi.class);
    }
}
