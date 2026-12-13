package com.example.taxigueme.repository;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;

import com.example.taxigueme.util.Recurso;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.List;

/**
 * El resultado de una consulta de Firestore escuchado en tiempo real como LiveData.
 * Igual que {@link DocumentoLiveData}, pero para listas (por ejemplo, los taxis
 * libres o el historial de viajes). Si la lista llega vacía, publica VACIO con el
 * mensaje indicado (p. ej. "No hay taxis libres cerca").
 */
public class ConsultaLiveData<T> extends LiveData<Recurso<List<T>>> {

    private final Query consulta;
    private final Class<T> tipo;
    @StringRes private final int mensajeVacio;
    private ListenerRegistration registro;

    public ConsultaLiveData(Query consulta, Class<T> tipo, @StringRes int mensajeVacio) {
        this.consulta = consulta;
        this.tipo = tipo;
        this.mensajeVacio = mensajeVacio;
    }

    @Override
    protected void onActive() {
        if (getValue() == null) setValue(Recurso.cargando());
        registro = consulta.addSnapshotListener((resultado, error) -> {
            if (error != null) {
                setValue(Recurso.error(ErroresFirebase.mensaje(error)));
                return;
            }
            List<T> lista = resultado.toObjects(tipo);
            setValue(lista.isEmpty() ? Recurso.vacio(mensajeVacio) : Recurso.exito(lista));
        });
    }

    @Override
    protected void onInactive() {
        if (registro != null) registro.remove();
        registro = null;
    }
}
