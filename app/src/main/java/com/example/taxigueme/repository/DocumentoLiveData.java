package com.example.taxigueme.repository;

import androidx.lifecycle.LiveData;

import com.example.taxigueme.util.Recurso;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;

/**
 * Un documento de Firestore escuchado en TIEMPO REAL como LiveData.
 *
 * <p>En la sesión 6 se leía con get(): una sola lectura. Aquí se usa
 * addSnapshotListener: Firestore avisa cada vez que el documento cambia en el
 * servidor (por ejemplo, cuando el taxi se mueve o el viaje cambia de estado), y
 * la pantalla que lo observa se actualiza sola. El listener se registra en
 * onActive() y se elimina en onInactive(), siguiendo el ciclo de vida de la vista.</p>
 */
public class DocumentoLiveData<T> extends LiveData<Recurso<T>> {

    private final DocumentReference referencia;
    private final Class<T> tipo;
    private ListenerRegistration registro;
    private boolean pendienteDeEnviar;

    public DocumentoLiveData(DocumentReference referencia, Class<T> tipo) {
        this.referencia = referencia;
        this.tipo = tipo;
    }

    /** true si el último valor tiene cambios locales aún no confirmados por el servidor. */
    public boolean isPendienteDeEnviar() {
        return pendienteDeEnviar;
    }

    @Override
    protected void onActive() {
        if (getValue() == null) setValue(Recurso.cargando());
        registro = referencia.addSnapshotListener(MetadataChanges.INCLUDE, (documento, error) -> {
            if (error != null) {
                setValue(Recurso.error(ErroresFirebase.mensaje(error)));
                return;
            }
            pendienteDeEnviar = documento != null && documento.getMetadata().hasPendingWrites();
            if (documento == null || !documento.exists()) {
                setValue(Recurso.vacio(0));
            } else {
                setValue(Recurso.exito(documento.toObject(tipo)));
            }
        });
    }

    @Override
    protected void onInactive() {
        if (registro != null) registro.remove();
        registro = null;
    }
}
