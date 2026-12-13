package com.example.taxigueme.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class SelectorTaxisTest {

    private static final Ubicacion RECOGIDA = new Ubicacion(38.0937, -3.6363);
    private static final Date AHORA = new Date(1_000_000_000L);

    private static Taxi taxi(String uid, double lat, double lng, long libreDesdeMs) {
        Taxi t = new Taxi();
        t.setUid(uid);
        t.setEstado(EstadoTaxi.LIBRE);
        t.setUbicacion(new Ubicacion(lat, lng));
        t.setLibreDesde(new Date(libreDesdeMs));
        t.setActualizado(AHORA);
        return t;
    }

    @Test
    public void ordenaDelMasCercanoAlMasLejano() {
        Taxi lejos = taxi("lejos", 38.1100, -3.6363, 0);   // ~1,8 km
        Taxi cerca = taxi("cerca", 38.0950, -3.6363, 0);   // ~150 m
        Taxi medio = taxi("medio", 38.1000, -3.6363, 0);   // ~700 m
        List<TaxiCercano> r = SelectorTaxis.ordenar(Arrays.asList(lejos, cerca, medio),
                RECOGIDA, 0, null, AHORA);
        assertEquals("cerca", r.get(0).getTaxi().getUid());
        assertEquals("medio", r.get(1).getTaxi().getUid());
        assertEquals("lejos", r.get(2).getTaxi().getUid());
    }

    @Test
    public void empateSeResuelvePorTiempoDeEspera() {
        // Los dos a ~150 m (mismo tramo de 50 m); "veterano" lleva más tiempo libre
        Taxi nuevo = taxi("nuevo", 38.0950, -3.6363, 900_000_000L);
        Taxi veterano = taxi("veterano", 38.0950, -3.6362, 100_000_000L);
        List<TaxiCercano> r = SelectorTaxis.ordenar(Arrays.asList(nuevo, veterano),
                RECOGIDA, 0, null, AHORA);
        assertEquals("veterano", r.get(0).getTaxi().getUid());
    }

    @Test
    public void descartaOcupadosRechazadosLejanosYDesconectados() {
        Taxi ocupado = taxi("ocupado", 38.0940, -3.6363, 0);
        ocupado.setEstado(EstadoTaxi.OCUPADO);
        Taxi rechazo = taxi("rechazo", 38.0941, -3.6363, 0);
        Taxi lejano = taxi("lejano", 38.2000, -3.6363, 0);           // ~12 km
        Taxi desconectado = taxi("desconectado", 38.0942, -3.6363, 0);
        desconectado.setActualizado(new Date(AHORA.getTime() - 10 * 60_000L));
        Taxi valido = taxi("valido", 38.0960, -3.6363, 0);

        List<TaxiCercano> r = SelectorTaxis.ordenar(
                Arrays.asList(ocupado, rechazo, lejano, desconectado, valido),
                RECOGIDA, 5_000, Collections.singletonList("rechazo"), AHORA);
        assertEquals(1, r.size());
        assertEquals("valido", r.get(0).getTaxi().getUid());
    }

    @Test
    public void listaVaciaSiNoHayTaxis() {
        assertTrue(SelectorTaxis.ordenar(Collections.emptyList(), RECOGIDA, 0, null, AHORA).isEmpty());
        assertTrue(SelectorTaxis.ordenar(null, RECOGIDA, 0, null, AHORA).isEmpty());
    }

    @Test
    public void minutosEstimados() {
        // 5 km a 25 km/h = 12 minutos
        assertEquals(12, new TaxiCercano(new Taxi(), 5_000).minutosEstimados(25));
        // Nunca menos de 1 minuto
        assertEquals(1, new TaxiCercano(new Taxi(), 10).minutosEstimados(25));
    }
}
