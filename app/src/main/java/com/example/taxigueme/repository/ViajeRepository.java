package com.example.taxigueme.repository;

import com.example.taxigueme.R;
import com.example.taxigueme.model.EstadoViaje;
import com.example.taxigueme.model.Usuario;
import com.example.taxigueme.model.Viaje;
import com.example.taxigueme.util.Constantes;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Query;

import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Viajes en Firestore, colección {@code viajes}. Es el documento compartido por
 * pasajero, taxista y servidor: los tres lo escuchan en tiempo real.
 */
public class ViajeRepository {

    /** Estados en los que un viaje sigue "vivo" (no ha pasado al historial). */
    public static final List<String> ESTADOS_ACTIVOS = Arrays.asList(
            EstadoViaje.SOLICITADO.name(), EstadoViaje.ACEPTADO.name(), EstadoViaje.EN_CURSO.name());

    /** Estados de los viajes que pasan al historial. */
    public static final List<String> ESTADOS_FINALES = Arrays.asList(
            EstadoViaje.FINALIZADO.name(), EstadoViaje.CANCELADO.name(), EstadoViaje.SIN_TAXIS.name());

    private final FirebaseFirestore db;
    private final CollectionReference viajes;

    public ViajeRepository() {
        this(FirebaseFirestore.getInstance());
    }

    ViajeRepository(FirebaseFirestore db) {
        this.db = db;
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

    /**
     * Característica 10: viajes terminados del usuario, del más reciente al más
     * antiguo. Necesita un índice compuesto (está en firestore.indexes.json).
     */
    public ConsultaLiveData<Viaje> escucharHistorial(String uid, boolean comoTaxista) {
        return new ConsultaLiveData<>(viajes
                .whereEqualTo(comoTaxista ? "taxistaId" : "pasajeroId", uid)
                .whereIn("estado", ESTADOS_FINALES)
                .orderBy("creado", Query.Direction.DESCENDING)
                .limit(50), Viaje.class, R.string.historial_vacio);
    }

    /** Oferta pendiente para un taxista: viaje SOLICITADO que el servidor le está ofreciendo. */
    public ConsultaLiveData<Viaje> escucharOfertaPara(String taxistaId) {
        return new ConsultaLiveData<>(viajes
                .whereEqualTo("taxistaOfrecidoId", taxistaId)
                .whereEqualTo("estado", EstadoViaje.SOLICITADO.name())
                .limit(1), Viaje.class, 0);
    }

    /**
     * El taxista acepta la oferta. Es una TRANSACCIÓN: se lee el viaje y solo se
     * acepta si sigue ofrecido a este taxista y no ha caducado. Si el pasajero
     * cancela en ese mismo instante, una de las dos escrituras falla y se reintenta
     * con los datos nuevos: nunca quedan los dos cambios mezclados.
     */
    public Task<Void> aceptarOferta(String viajeId, String taxistaId, Usuario taxista) {
        DocumentReference ref = viajes.document(viajeId);
        return db.runTransaction(tx -> {
            DocumentSnapshot doc = tx.get(ref);
            Viaje viaje = doc.toObject(Viaje.class);
            Date expira = viaje != null ? viaje.getOfertaExpira() : null;
            if (viaje == null || viaje.getEstado() != EstadoViaje.SOLICITADO
                    || !taxistaId.equals(viaje.getTaxistaOfrecidoId())
                    || (expira != null && expira.before(new Date()))) {
                throw new FirebaseFirestoreException("La oferta ya no está disponible",
                        FirebaseFirestoreException.Code.ABORTED);
            }
            Map<String, Object> cambios = new HashMap<>();
            cambios.put("estado", EstadoViaje.ACEPTADO.name());
            cambios.put("taxistaId", taxistaId);
            cambios.put("taxistaNombre", taxista.getNombre());
            cambios.put("taxistaMatricula", taxista.getMatricula());
            cambios.put("aceptado", FieldValue.serverTimestamp());
            cambios.put("taxistaOfrecidoId", null);
            cambios.put("ofertaExpira", null);
            tx.update(ref, cambios);
            return null;
        });
    }

    /**
     * El taxista rechaza (o se le agota el tiempo). Se apunta en taxistasDescartados
     * para no volver a ofrecérselo; la Cloud Function pasa entonces al siguiente taxi.
     */
    public Task<Void> rechazarOferta(String viajeId, String taxistaId) {
        return viajes.document(viajeId).update(
                "taxistaOfrecidoId", null,
                "ofertaExpira", null,
                "taxistasDescartados", FieldValue.arrayUnion(taxistaId));
    }

    /** El taxista ha recogido al pasajero: ACEPTADO → EN_CURSO. */
    public Task<Void> iniciar(String viajeId) {
        return viajes.document(viajeId).update(
                "estado", EstadoViaje.EN_CURSO.name(),
                "iniciado", FieldValue.serverTimestamp());
    }

    /** Llegada al destino: EN_CURSO → FINALIZADO. El servidor deja el taxi LIBRE. */
    public Task<Void> finalizar(String viajeId) {
        return viajes.document(viajeId).update(
                "estado", EstadoViaje.FINALIZADO.name(),
                "finalizado", FieldValue.serverTimestamp());
    }

    /** El pasajero cancela (solo se permite antes de empezar el trayecto). */
    public Task<Void> cancelar(String viajeId) {
        return viajes.document(viajeId).update("estado", EstadoViaje.CANCELADO.name());
    }
}
