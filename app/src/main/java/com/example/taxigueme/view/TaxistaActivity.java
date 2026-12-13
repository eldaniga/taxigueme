package com.example.taxigueme.view;

import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;

import com.example.taxigueme.R;
import com.example.taxigueme.repository.GpsLiveData;
import com.example.taxigueme.util.Recurso;
import com.example.taxigueme.viewmodel.TaxistaViewModel;

/**
 * Interfaz del TAXISTA (panel). En los siguientes commits contendrá el mapa,
 * el interruptor de servicio y las ofertas de viaje.
 */
public class TaxistaActivity extends UbicacionActivity {

    private TaxistaViewModel viewModel;

    @Override
    protected int layout() {
        return R.layout.activity_taxista;
    }

    @NonNull
    @Override
    protected GpsLiveData gps() {
        if (viewModel == null) viewModel = new ViewModelProvider(this).get(TaxistaViewModel.class);
        return viewModel.getGps();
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
        // Commit 8: comprobación del GPS (en el commit 9/10 se sustituye por el mapa)
        TextView posicion = findViewById(R.id.posicionTextView);
        viewModel.getMiUbicacion().observe(this, u ->
                posicion.setText(getString(R.string.tu_posicion, u.toString())));
    }
}
