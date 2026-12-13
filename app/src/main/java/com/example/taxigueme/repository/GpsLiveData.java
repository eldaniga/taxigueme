package com.example.taxigueme.repository;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.taxigueme.model.Ubicacion;

/**
 * Posición del dispositivo como LiveData, a partir del código de la sesión 7.
 *
 * <p>Mismas piezas que en la práctica: {@link LocationManager}, el proveedor
 * GPS_PROVIDER, requestLocationUpdates(1000 ms, 1 m) y removeUpdates. La diferencia
 * es que no hace falta llamar a removeUpdates desde onPause: LiveData sabe si hay
 * alguna pantalla visible observándolo. Con la primera pantalla activa se ejecuta
 * {@link #onActive()} y se empieza a escuchar; cuando ninguna lo está, se ejecuta
 * {@link #onInactive()} y se deja de escuchar (ahorro de batería, como pide la S7).</p>
 *
 * <p>Además del GPS se escucha el proveedor de red, si está activo, para tener una
 * primera posición aproximada en interiores mientras el GPS consigue señal.</p>
 */
public class GpsLiveData extends LiveData<Ubicacion> {

    /** Situación del GPS, para que la vista muestre el aviso adecuado. */
    public enum Estado {
        /** Falta el permiso de ubicación precisa. */
        SIN_PERMISO,
        /** El usuario tiene la ubicación del sistema apagada. */
        GPS_DESACTIVADO,
        /** Escuchando, pero aún no ha llegado ninguna posición. */
        ESPERANDO,
        /** Recibiendo posiciones. */
        ACTIVO
    }

    private static final long INTERVALO_MS = 1000L;     // sesión 7
    private static final float DISTANCIA_MIN_M = 1.0f;  // sesión 7
    /** Si la última lectura GPS tiene más de 10 s, se acepta una de red. */
    private static final long CADUCIDAD_GPS_MS = 10_000L;

    private final Context contexto;
    private final LocationManager locationManager;
    private final MutableLiveData<Estado> estado = new MutableLiveData<>(Estado.ESPERANDO);
    private Location ultima;

    /**
     * En Android 10 y anteriores los tres últimos métodos de LocationListener no
     * tienen implementación por defecto: si no se escriben, la app falla en esos
     * móviles al cambiar el estado del proveedor. Por eso se implementan todos.
     */
    private final LocationListener listener = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location location) {
            if (!esMejor(location)) return;
            ultima = location;
            estado.setValue(Estado.ACTIVO);
            setValue(new Ubicacion(location.getLatitude(), location.getLongitude()));
        }

        @Override
        public void onProviderDisabled(@NonNull String provider) {
            if (LocationManager.GPS_PROVIDER.equals(provider)) {
                ultima = null;
                estado.setValue(Estado.GPS_DESACTIVADO);
            }
        }

        @Override
        public void onProviderEnabled(@NonNull String provider) {
            if (LocationManager.GPS_PROVIDER.equals(provider)) iniciar();
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onStatusChanged(String provider, int status, Bundle extras) {
            // Obsoleto desde Android 10; se deja vacío a propósito.
        }
    };

    public GpsLiveData(Context contexto) {
        this.contexto = contexto.getApplicationContext();
        this.locationManager = (LocationManager) this.contexto.getSystemService(Context.LOCATION_SERVICE);
    }

    public LiveData<Estado> getEstado() {
        return estado;
    }

    /** Sesión 7: solo la ubicación PRECISA autoriza a usar el GPS. */
    public static boolean tienePermisoPreciso(Context contexto) {
        return ContextCompat.checkSelfPermission(contexto, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    protected void onActive() {
        iniciar();
    }

    @Override
    protected void onInactive() {
        locationManager.removeUpdates(listener);
    }

    /** Volver a intentarlo tras conceder el permiso o activar el GPS. */
    public void reintentar() {
        if (hasActiveObservers()) iniciar();
    }

    private void iniciar() {
        // Las tres condiciones de la sesión 7: permiso declarado, concedido y proveedor activo.
        if (!tienePermisoPreciso(contexto)) {
            estado.setValue(Estado.SIN_PERMISO);
            return;
        }
        boolean gpsActivo = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        estado.setValue(!gpsActivo ? Estado.GPS_DESACTIVADO
                : getValue() == null ? Estado.ESPERANDO : Estado.ACTIVO);
        try {
            locationManager.removeUpdates(listener);
            // Se registra aunque el GPS esté apagado: así llega onProviderEnabled al encenderlo.
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER,
                    INTERVALO_MS, DISTANCIA_MIN_M, listener, Looper.getMainLooper());
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,
                        INTERVALO_MS, DISTANCIA_MIN_M, listener, Looper.getMainLooper());
            }
        } catch (SecurityException | IllegalArgumentException e) {
            estado.setValue(Estado.SIN_PERMISO);
        }
    }

    /** Se prefiere el GPS; una lectura de red solo cuenta si el GPS lleva un rato callado. */
    private boolean esMejor(Location nueva) {
        if (ultima == null || LocationManager.GPS_PROVIDER.equals(nueva.getProvider())) return true;
        boolean ultimaEsGps = LocationManager.GPS_PROVIDER.equals(ultima.getProvider());
        return !ultimaEsGps || nueva.getTime() - ultima.getTime() > CADUCIDAD_GPS_MS;
    }
}
