package com.example.taxigueme.model;

/**
 * Un viaje terminado tal como se guarda en el historial local (SQLite) y se
 * muestra en la lista. Es una versión plana de {@link Viaje}: solo lo necesario
 * para listarlo, sin depender de Firestore.
 */
public class EntradaHistorial {

    private final String viajeId;
    private final long fechaMs;
    private final EstadoViaje estado;
    private final double distanciaMetros;
    private final double precio;
    /** Nombre de la otra persona: el taxista (si soy pasajero) o el pasajero (si soy taxista). */
    private final String otraPersona;
    private final String matricula;

    public EntradaHistorial(String viajeId, long fechaMs, EstadoViaje estado, double distanciaMetros,
                            double precio, String otraPersona, String matricula) {
        this.viajeId = viajeId;
        this.fechaMs = fechaMs;
        this.estado = estado;
        this.distanciaMetros = distanciaMetros;
        this.precio = precio;
        this.otraPersona = otraPersona;
        this.matricula = matricula;
    }

    /** Convierte un viaje de Firestore en una entrada del historial vista por {@code uid}. */
    public static EntradaHistorial desde(Viaje v, String uid) {
        boolean soyTaxista = uid != null && uid.equals(v.getTaxistaId());
        long fecha = v.getFinalizado() != null ? v.getFinalizado().getTime()
                : v.getCreado() != null ? v.getCreado().getTime() : 0;
        return new EntradaHistorial(v.getId(), fecha, v.getEstado(), v.getDistanciaMetros(),
                v.getPrecioEstimado(), soyTaxista ? v.getPasajeroNombre() : v.getTaxistaNombre(),
                soyTaxista ? null : v.getTaxistaMatricula());
    }

    public String getViajeId() { return viajeId; }
    public long getFechaMs() { return fechaMs; }
    public EstadoViaje getEstado() { return estado; }
    public double getDistanciaMetros() { return distanciaMetros; }
    public double getPrecio() { return precio; }
    public String getOtraPersona() { return otraPersona; }
    public String getMatricula() { return matricula; }
}
