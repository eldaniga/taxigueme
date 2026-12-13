package com.example.taxigueme.repository;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

/**
 * ¿Hay conexión a Internet? Como LiveData, para que cualquier pantalla muestre u
 * oculte el aviso "Sin conexión" en cuanto cambie (característica 9).
 *
 * <p>Usa ConnectivityManager.registerNetworkCallback (API 21+): Android avisa al
 * aparecer o desaparecer una red con Internet. Se escucha solo mientras alguna
 * pantalla visible lo observa. Es única para toda la app (getInstancia).</p>
 */
public class ConexionLiveData extends LiveData<Boolean> {

    private static ConexionLiveData instancia;

    private final ConnectivityManager gestor;
    private int redesActivas;

    private final ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
        @Override
        public void onAvailable(@NonNull Network red) {
            redesActivas++;
            postValue(true);
        }

        @Override
        public void onLost(@NonNull Network red) {
            redesActivas = Math.max(0, redesActivas - 1);
            if (redesActivas == 0) postValue(hayConexionAhora());
        }
    };

    public static synchronized ConexionLiveData getInstancia(Context contexto) {
        if (instancia == null) instancia = new ConexionLiveData(contexto.getApplicationContext());
        return instancia;
    }

    private ConexionLiveData(Context contexto) {
        gestor = (ConnectivityManager) contexto.getSystemService(Context.CONNECTIVITY_SERVICE);
        setValue(hayConexionAhora());
    }

    /** true si hay conexión (o si aún no se sabe: se supone que sí). */
    public boolean hayConexion() {
        return !Boolean.FALSE.equals(getValue());
    }

    @Override
    protected void onActive() {
        redesActivas = 0;
        setValue(hayConexionAhora());
        NetworkRequest peticion = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();
        gestor.registerNetworkCallback(peticion, callback);
    }

    @Override
    protected void onInactive() {
        gestor.unregisterNetworkCallback(callback);
    }

    private boolean hayConexionAhora() {
        Network activa = gestor.getActiveNetwork(); // API 23
        if (activa == null) return false;
        NetworkCapabilities capacidades = gestor.getNetworkCapabilities(activa);
        return capacidades != null && capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
}
