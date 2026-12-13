package com.example.taxigueme.util;

import androidx.annotation.Nullable;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Comprobaciones de los formularios de acceso y registro, antes de llamar a Firebase.
 *
 * <p>Igual que en la sesión 5, la validación del cliente solo evita peticiones
 * inútiles y da avisos rápidos; la validación definitiva la hace el servidor.
 * Está en Java puro (sin Android) para poder probarla con tests unitarios.</p>
 */
public final class ValidadorFormulario {

    /** Longitud mínima de contraseña que exige Firebase Authentication. */
    public static final int LONGITUD_MIN_PASSWORD = 6;

    /** Mismo criterio práctico que Patterns.EMAIL_ADDRESS de la sesión 5. */
    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Za-z0-9+_.%-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");

    /** Matrícula española actual: 4 números y 3 consonantes (p. ej. 1234 BCD). */
    private static final Pattern MATRICULA = Pattern.compile(
            "^[0-9]{4}[BCDFGHJKLMNPRSTVWXYZ]{3}$");

    private ValidadorFormulario() {
    }

    public static boolean emailValido(@Nullable String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    public static boolean passwordValida(@Nullable String password) {
        return password != null && password.length() >= LONGITUD_MIN_PASSWORD;
    }

    /** Ejercicio propuesto de la sesión 5: las dos contraseñas deben coincidir. */
    public static boolean passwordsCoinciden(@Nullable String password, @Nullable String confirmacion) {
        return password != null && password.equals(confirmacion);
    }

    public static boolean nombreValido(@Nullable String nombre) {
        return nombre != null && nombre.trim().length() >= 2;
    }

    public static boolean matriculaValida(@Nullable String matricula) {
        return matricula != null && MATRICULA.matcher(normalizarMatricula(matricula)).matches();
    }

    /** Quita espacios y guiones y pasa a mayúsculas: "1234-bcd" → "1234BCD". */
    public static String normalizarMatricula(String matricula) {
        return matricula.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }
}
