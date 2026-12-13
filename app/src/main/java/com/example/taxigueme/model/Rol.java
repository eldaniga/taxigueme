package com.example.taxigueme.model;

/**
 * Tipo de cuenta. Se elige al registrarse y decide qué interfaz ve el usuario
 * y qué puede hacer según las reglas de seguridad de Firestore.
 */
public enum Rol {
    PASAJERO,
    TAXISTA
}
