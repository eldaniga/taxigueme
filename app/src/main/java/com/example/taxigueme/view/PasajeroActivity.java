package com.example.taxigueme.view;

import android.os.Bundle;
import android.widget.TextView;

import com.example.taxigueme.R;
import com.example.taxigueme.util.Recurso;

/**
 * Interfaz del PASAJERO. En los siguientes commits contendrá el mapa, los taxis
 * cercanos y la solicitud de viaje.
 */
public class PasajeroActivity extends SesionActivity {

    @Override
    protected int layout() {
        return R.layout.activity_pasajero;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        TextView saludo = findViewById(R.id.saludoTextView);
        sesion.getPerfil().observe(this, r -> {
            if (r != null && r.getEstado() == Recurso.Estado.EXITO && r.getDatos() != null) {
                saludo.setText(getString(R.string.saludo, r.getDatos().getNombre()));
            }
        });
    }
}
