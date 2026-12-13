package com.example.taxigueme.view;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;

import com.example.taxigueme.R;
import com.example.taxigueme.model.EntradaHistorial;
import com.example.taxigueme.model.ResumenHistorial;
import com.example.taxigueme.model.Rol;
import com.example.taxigueme.util.Constantes;
import com.example.taxigueme.util.Formato;
import com.example.taxigueme.util.Recurso;
import com.example.taxigueme.viewmodel.HistorialViewModel;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.List;

/**
 * VISTA del historial de viajes (característica 10), abierta desde el menú de
 * opciones (sesión 3). Lista con ListView + ArrayAdapter (sesiones 2 y 4); al tocar
 * un viaje se abre su pantalla con el recorrido en el mapa.
 */
public class HistorialActivity extends SesionActivity {

    private HistorialViewModel viewModel;
    private HistorialAdapter adaptador;
    private TextView resumen, mensaje, avisoLocal;
    private View progreso;

    @Override
    protected int layout() {
        return R.layout.activity_historial;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        ((MaterialToolbar) findViewById(R.id.barra)).setNavigationOnClickListener(v -> finish());
        resumen = findViewById(R.id.resumenTextView);
        mensaje = findViewById(R.id.mensajeTextView);
        avisoLocal = findViewById(R.id.avisoLocalTextView);
        progreso = findViewById(R.id.progreso);

        ListView lista = findViewById(R.id.lista);
        adaptador = new HistorialAdapter(this, new ArrayList<>());
        lista.setAdapter(adaptador);
        lista.setEmptyView(mensaje);
        // Sesión 2: setOnItemClickListener recibe la posición pulsada
        lista.setOnItemClickListener((padre, v, posicion, id) -> {
            EntradaHistorial e = adaptador.getItem(posicion);
            if (e == null) return;
            Intent intent = new Intent(this, ViajeActivity.class);
            intent.putExtra(Constantes.EXTRA_VIAJE_ID, e.getViajeId());
            startActivity(intent);
        });

        viewModel = new ViewModelProvider(this).get(HistorialViewModel.class);
        viewModel.getHistorial().observe(this, this::mostrar);
        viewModel.getDesdeCopiaLocal().observe(this, local ->
                avisoLocal.setVisibility(Boolean.TRUE.equals(local) ? View.VISIBLE : View.GONE));
        // El rol decide si se buscan los viajes como pasajero o como taxista
        sesion.getPerfil().observe(this, r -> {
            if (r != null && r.getEstado() == Recurso.Estado.EXITO && r.getDatos() != null) {
                viewModel.iniciar(r.getDatos().getRol() == Rol.TAXISTA);
            }
        });
    }

    private void mostrar(Recurso<List<EntradaHistorial>> recurso) {
        if (recurso == null) return;
        progreso.setVisibility(recurso.estaCargando() ? View.VISIBLE : View.GONE);
        adaptador.clear();
        if (recurso.getEstado() == Recurso.Estado.EXITO) {
            adaptador.addAll(recurso.getDatos());
            ResumenHistorial r = ResumenHistorial.de(recurso.getDatos());
            resumen.setVisibility(View.VISIBLE);
            resumen.setText(getResources().getQuantityString(R.plurals.resumen_historial,
                    r.getViajes(), r.getViajes(), Formato.distancia(r.getMetros()), Formato.precio(r.getEuros())));
        } else {
            resumen.setVisibility(View.GONE);
            mensaje.setText(recurso.estaCargando() ? R.string.cargando : recurso.getMensaje());
        }
        adaptador.notifyDataSetChanged();
    }
}
