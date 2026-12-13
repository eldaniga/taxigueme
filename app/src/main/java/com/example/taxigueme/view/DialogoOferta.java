package com.example.taxigueme.view;

import android.content.Context;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.taxigueme.R;
import com.example.taxigueme.model.TaxiCercano;
import com.example.taxigueme.model.Ubicacion;
import com.example.taxigueme.model.Viaje;
import com.example.taxigueme.util.Constantes;
import com.example.taxigueme.util.Formato;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;

/**
 * Diálogo que ve el taxista cuando el servidor le ofrece un viaje: distancia hasta
 * la recogida, trayecto, precio estimado y una cuenta atrás. Si el tiempo se agota
 * sin respuesta, se rechaza automáticamente y el viaje pasa al siguiente taxi.
 */
public class DialogoOferta {

    public interface Respuesta {
        void aceptar(Viaje viaje);

        void rechazar(Viaje viaje);
    }

    private final AlertDialog dialogo;
    private final Viaje viaje;
    private CountDownTimer cuentaAtras;
    private boolean respondido;

    public DialogoOferta(Context contexto, Viaje viaje, Ubicacion miPosicion, Respuesta respuesta) {
        this.viaje = viaje;
        View vista = LayoutInflater.from(contexto).inflate(R.layout.dialogo_oferta, null);
        TextView recogida = vista.findViewById(R.id.recogidaTextView);
        TextView trayecto = vista.findViewById(R.id.trayectoTextView);
        TextView cuenta = vista.findViewById(R.id.cuentaAtrasTextView);
        LinearProgressIndicator barra = vista.findViewById(R.id.cuentaAtrasProgreso);

        if (miPosicion != null) {
            double metros = miPosicion.distanciaMetrosA(viaje.getOrigen());
            recogida.setText(contexto.getString(R.string.oferta_recogida, Formato.distancia(metros),
                    new TaxiCercano(null, metros).minutosEstimados(Constantes.VELOCIDAD_MEDIA_KMH)));
        } else {
            recogida.setText(R.string.oferta_recogida_sin_gps);
        }
        trayecto.setText(contexto.getString(R.string.oferta_trayecto,
                Formato.distancia(viaje.getDistanciaMetros()), Formato.precio(viaje.getPrecioEstimado())));

        dialogo = new MaterialAlertDialogBuilder(contexto)
                .setTitle(contexto.getString(R.string.oferta_titulo,
                        viaje.getPasajeroNombre() != null ? viaje.getPasajeroNombre() : ""))
                .setIcon(R.drawable.ic_taxi)
                .setView(vista)
                .setCancelable(false)
                .setNegativeButton(R.string.rechazar, (d, w) -> responder(() -> respuesta.rechazar(viaje)))
                .setPositiveButton(R.string.aceptar, (d, w) -> responder(() -> respuesta.aceptar(viaje)))
                .create();

        // Tiempo restante según la hora límite que fijó el servidor
        long total = Constantes.SEGUNDOS_PARA_ACEPTAR * 1000L;
        long restante = viaje.getOfertaExpira() != null
                ? viaje.getOfertaExpira().getTime() - System.currentTimeMillis() : total;
        restante = Math.max(0, Math.min(total, restante));
        cuentaAtras = new CountDownTimer(restante, 200) {
            @Override
            public void onTick(long ms) {
                cuenta.setText(contexto.getString(R.string.oferta_cuenta_atras, (int) Math.ceil(ms / 1000.0)));
                barra.setProgress((int) (1000 * ms / total));
            }

            @Override
            public void onFinish() {
                responder(() -> respuesta.rechazar(viaje));
                dialogo.dismiss();
            }
        };
    }

    public String getViajeId() {
        return viaje.getId();
    }

    public void mostrar() {
        dialogo.show();
        cuentaAtras.start();
    }

    /** Cierra sin responder (p. ej. el servidor retiró la oferta o el pasajero canceló). */
    public void cerrar() {
        respondido = true;
        cuentaAtras.cancel();
        if (dialogo.isShowing()) dialogo.dismiss();
    }

    private void responder(Runnable accion) {
        if (respondido) return;
        respondido = true;
        cuentaAtras.cancel();
        accion.run();
    }
}
