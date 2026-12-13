package com.example.taxigueme.viewmodel;

import androidx.annotation.StringRes;

/**
 * Errores de validación de cada campo del formulario de acceso/registro.
 * Cada valor es un recurso de texto (R.string...) o 0 si el campo es correcto.
 * La vista los coloca junto a su campo, como setError() en la sesión 5.
 */
public final class ErroresFormulario {

    @StringRes public int nombre;
    @StringRes public int email;
    @StringRes public int password;
    @StringRes public int confirmacion;
    @StringRes public int rol;
    @StringRes public int matricula;

    public boolean hayErrores() {
        return nombre != 0 || email != 0 || password != 0
                || confirmacion != 0 || rol != 0 || matricula != 0;
    }
}
