package com.example.taxigueme.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ValidadorFormularioTest {

    @Test
    public void emails() {
        assertTrue(ValidadorFormulario.emailValido("ana@red.ujaen.es"));
        assertTrue(ValidadorFormulario.emailValido("  ana.lopez+taxi@gmail.com "));
        assertFalse(ValidadorFormulario.emailValido("ana@"));
        assertFalse(ValidadorFormulario.emailValido("ana.gmail.com"));
        assertFalse(ValidadorFormulario.emailValido(""));
        assertFalse(ValidadorFormulario.emailValido(null));
    }

    @Test
    public void passwordMinimoSeisCaracteres() {
        assertFalse(ValidadorFormulario.passwordValida("12345"));
        assertTrue(ValidadorFormulario.passwordValida("123456"));
        assertFalse(ValidadorFormulario.passwordValida(null));
    }

    @Test
    public void confirmacionDePassword() {
        assertTrue(ValidadorFormulario.passwordsCoinciden("secreto1", "secreto1"));
        assertFalse(ValidadorFormulario.passwordsCoinciden("secreto1", "secreto2"));
        assertFalse(ValidadorFormulario.passwordsCoinciden(null, null));
    }

    @Test
    public void nombre() {
        assertTrue(ValidadorFormulario.nombreValido("Ana"));
        assertFalse(ValidadorFormulario.nombreValido(" a "));
        assertFalse(ValidadorFormulario.nombreValido(null));
    }

    @Test
    public void matriculas() {
        assertTrue(ValidadorFormulario.matriculaValida("1234BCD"));
        assertTrue(ValidadorFormulario.matriculaValida("1234 bcd"));
        assertTrue(ValidadorFormulario.matriculaValida("1234-BCD"));
        assertFalse(ValidadorFormulario.matriculaValida("1234 ABC")); // sin vocales
        assertFalse(ValidadorFormulario.matriculaValida("123 BCD"));
        assertFalse(ValidadorFormulario.matriculaValida(null));
        assertEquals("1234BCD", ValidadorFormulario.normalizarMatricula(" 1234-bcd "));
    }
}
