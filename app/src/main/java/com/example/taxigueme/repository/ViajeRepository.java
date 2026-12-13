package com.example.taxigueme.repository;

import com.example.taxigueme.model.EstadoViaje;
import com.example.taxigueme.model.Viaje;
import com.example.taxigueme.util.Constantes;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Arrays;
import java.util.List;

/**
 * Viajes en Firestore, colección {@code viajes}. Es el documento compartido por
 * pasajero, taxista y servidor: los tres lo escuchan en tiempo real.
 */
public class ViajeRepository {

    /** Estados en los que un viaje sigue "vivo" (no ha pasado al historial). */
    public static final List<String> ESTADOS_ACTIVOS = Arrays.asList(
            EstadoViaje.SOLICITADO.name(), EstadoViaje.ACEPTADO.name(), EstadoViaje.EN_CURSO.name());

    private final CollectionReference viajes;

    public ViajeRepository() {
        this(FirebaseFirestore.getInstance());
    }

    ViajeRepository(FirebaseFirestore db) {
        this.viajes = db.collection(Constantes.COL_VIAJES);
    }

    /**
     * Crea la solicitud y devuelve su referencia AL MOMENTO.
     *
     * <p>El id se genera en el propio móvil (document() sin argumentos), así que no
     * hace falta esperar al servidor para conocerlo. Firestore guarda la escritura
     * en local y la envía en cuanto hay red: sin conexión la solicitud no se pierde
     * (característica 9). La tarea de set() solo termina cuando el servidor confirma.</p>
     */
    public DocumentReference crear(Viaje viaje) {
        DocumentReference referencia = viajes.document();
        referencia.set(viaje);
        return referencia;
    }

    public DocumentoLiveData<Viaje> escuchar(String viajeId) {
        return new DocumentoLiveData<>(viajes.document(viajeId), Viaje.class);
    }

    /** El viaje no terminado del pasajero, si lo tiene (para retomarlo al volver a la app). */
    public ConsultaLiveData<Viaje> escucharViajeActivoPasajero(String pasajeroId) {
        return new ConsultaLiveData<>(viajes
                .whereEqualTo("pasajeroId", pasajeroId)
                .whereIn("estado", ESTADOS_ACTIVOS)
                .limit(1), Viaje.class, 0);
    }

    /** El pasajero cancela (solo se permite antes de empezar el trayecto). */
    public Task<Void> cancelar(String viajeId) {
        return viajes.document(viajeId).update("estado", EstadoViaje.CANCELADO.name());
    }
}
