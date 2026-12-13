package com.example.taxigueme.util;

import java.text.NumberFormat;
import java.util.Locale;

/** Formato de distancias y precios para mostrarlos al usuario. */
public final class Formato {

    private static final Locale ES = Locale.forLanguageTag("es-ES");

    private Formato() {
    }

    /** 340 → "340 m"; 2345 → "2,3 km". */
    public static String distancia(double metros) {
        return metros < 1000
                ? String.format(ES, "%d m", Math.round(metros / 10) * 10)
                : String.format(ES, "%.1f km", metros / 1000);
    }

    /** 7.4 → "7,40 €". */
    public static String precio(double euros) {
        return NumberFormat.getCurrencyInstance(ES).format(euros);
    }
}
