package com.example.taxigueme.util;

import android.app.Activity;
import android.content.Intent;

import com.example.taxigueme.model.Rol;
import com.example.taxigueme.view.AuthActivity;
import com.example.taxigueme.view.PasajeroActivity;
import com.example.taxigueme.view.TaxistaActivity;

/**
 * Navegación entre pantallas principales con Intent (sesión 1).
 *
 * <p>Las banderas NEW_TASK | CLEAR_TASK (sesión 5) vacían la pila de actividades:
 * tras iniciar o cerrar sesión, el botón Atrás no puede volver a una pantalla
 * que ya no corresponde.</p>
 */
public final class Navegacion {

    private Navegacion() {
    }

    /** Abre la interfaz que corresponde al rol: el núcleo de la característica 1. */
    public static void abrirSegunRol(Activity origen, Rol rol) {
        Class<? extends Activity> destino =
                rol == Rol.TAXISTA ? TaxistaActivity.class : PasajeroActivity.class;
        abrirLimpiandoPila(origen, new Intent(origen, destino));
    }

    public static void abrirAcceso(Activity origen) {
        abrirLimpiandoPila(origen, new Intent(origen, AuthActivity.class));
    }

    private static void abrirLimpiandoPila(Activity origen, Intent intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        origen.startActivity(intent);
        origen.finish();
    }
}
