package com.example.taxigueme.view;

import android.content.Context;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.taxigueme.R;
import com.example.taxigueme.model.EntradaHistorial;
import com.example.taxigueme.util.Formato;

import java.util.List;

/**
 * Adaptador de la lista del historial. Es un ArrayAdapter como en las sesiones 2 y
 * 4, pero con un diseño propio por fila (fecha, estado, distancia, precio y la otra
 * persona del viaje) en vez de android.R.layout.simple_list_item_1.
 */
public class HistorialAdapter extends ArrayAdapter<EntradaHistorial> {

    public HistorialAdapter(@NonNull Context contexto, @NonNull List<EntradaHistorial> entradas) {
        super(contexto, R.layout.item_historial, entradas);
    }

    /** Patrón ViewHolder: se buscan las vistas una vez por fila y se reutilizan al desplazar. */
    private static final class Fila {
        TextView fecha, estado, datos, persona;
    }

    @NonNull
    @Override
    public View getView(int posicion, View vista, @NonNull ViewGroup padre) {
        Fila fila;
        if (vista == null) {
            vista = LayoutInflater.from(getContext()).inflate(R.layout.item_historial, padre, false);
            fila = new Fila();
            fila.fecha = vista.findViewById(R.id.fechaTextView);
            fila.estado = vista.findViewById(R.id.estadoTextView);
            fila.datos = vista.findViewById(R.id.datosTextView);
            fila.persona = vista.findViewById(R.id.personaTextView);
            vista.setTag(fila);
        } else {
            fila = (Fila) vista.getTag();
        }
        EntradaHistorial e = getItem(posicion);
        if (e == null) return vista;
        Context c = getContext();

        fila.fecha.setText(e.getFechaMs() > 0 ? DateUtils.formatDateTime(c, e.getFechaMs(),
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_ABBREV_MONTH)
                : c.getString(R.string.fecha_desconocida));
        int texto, color;
        switch (e.getEstado()) {
            case FINALIZADO: texto = R.string.estado_hist_finalizado; color = R.color.estado_libre; break;
            case CANCELADO: texto = R.string.estado_hist_cancelado; color = R.color.estado_ocupado; break;
            default: texto = R.string.estado_hist_sin_taxis; color = R.color.estado_fuera_servicio; break;
        }
        fila.estado.setText(texto);
        fila.estado.setTextColor(ContextCompat.getColor(c, color));
        fila.datos.setText(c.getString(R.string.resumen_viaje,
                Formato.distancia(e.getDistanciaMetros()), Formato.precio(e.getPrecio())));
        boolean conPersona = e.getOtraPersona() != null;
        fila.persona.setVisibility(conPersona ? View.VISIBLE : View.GONE);
        if (conPersona) {
            fila.persona.setText(e.getMatricula() != null
                    ? c.getString(R.string.con_taxista, e.getOtraPersona(), e.getMatricula())
                    : c.getString(R.string.con_pasajero, e.getOtraPersona()));
        }
        return vista;
    }
}
