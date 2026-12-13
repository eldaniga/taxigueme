package com.example.taxigueme.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RecursoTest {

    @Test
    public void cargandoNoTieneDatos() {
        Recurso<String> r = Recurso.cargando();
        assertTrue(r.estaCargando());
        assertNull(r.getDatos());
    }

    @Test
    public void exitoLlevaLosDatos() {
        Recurso<String> r = Recurso.exito("hola");
        assertEquals(Recurso.Estado.EXITO, r.getEstado());
        assertEquals("hola", r.getDatos());
        assertFalse(r.estaCargando());
    }

    @Test
    public void errorYVacioLlevanMensaje() {
        assertEquals(42, Recurso.error(42).getMensaje());
        assertEquals(Recurso.Estado.VACIO, Recurso.vacio(7).getEstado());
        assertEquals(7, Recurso.vacio(7).getMensaje());
    }
}
