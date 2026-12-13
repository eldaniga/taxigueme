package com.example.taxigueme.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Un viaje, en Firestore en {@code viajes/{id}}. Es el documento que comparten
 * pasajero, taxista y servidor: los dos móviles lo escuchan en tiempo real, así que
 * cualquier cambio de estado se ve al instante en ambos.
 */
public class Viaje {

    @DocumentId
    private String id;

    private String pasajeroId;
    private String pasajeroNombre;
    private Ubicacion origen;
    private Ubicacion destino;
    private double distanciaMetros;
    private double precioEstimado;

    private EstadoViaje estado = EstadoViaje.SOLICITADO;

    /** Taxista al que el servidor está ofreciendo ahora el viaje (o null). */
    private String taxistaOfrecidoId;
    /** Hasta cuándo puede aceptar la oferta antes de que pase al siguiente taxi. */
    private Date ofertaExpira;
    /** Taxistas que ya rechazaron o dejaron caducar la oferta: no se repiten. */
    private List<String> taxistasDescartados = new ArrayList<>();

    /** Taxista que aceptó el viaje. */
    private String taxistaId;
    private String taxistaNombre;
    private String taxistaMatricula;

    @ServerTimestamp
    private Date creado;
    private Date aceptado;
    private Date iniciado;
    private Date finalizado;

    public Viaje() {
    }

    /** Crea una solicitud nueva calculando distancia y precio estimado. */
    public static Viaje nuevaSolicitud(String pasajeroId, String pasajeroNombre,
                                       Ubicacion origen, Ubicacion destino) {
        Viaje viaje = new Viaje();
        viaje.pasajeroId = pasajeroId;
        viaje.pasajeroNombre = pasajeroNombre;
        viaje.origen = origen;
        viaje.destino = destino;
        viaje.distanciaMetros = origen.distanciaMetrosA(destino);
        viaje.precioEstimado = Tarifa.estimar(viaje.distanciaMetros);
        viaje.estado = EstadoViaje.SOLICITADO;
        return viaje;
    }

    /**
     * Cambia el estado solo si la transición es válida y anota la hora del cambio.
     *
     * @throws IllegalStateException si la transición no está permitida
     */
    public void cambiarEstado(EstadoViaje nuevo, Date ahora) {
        if (!estado.puedePasarA(nuevo)) {
            throw new IllegalStateException("Transición no permitida: " + estado + " → " + nuevo);
        }
        estado = nuevo;
        if (nuevo == EstadoViaje.ACEPTADO) aceptado = ahora;
        else if (nuevo == EstadoViaje.EN_CURSO) iniciado = ahora;
        else if (nuevo == EstadoViaje.FINALIZADO) finalizado = ahora;
    }

    /** El taxista indicado participa en el viaje (oferta pendiente o asignado). */
    @Exclude
    public boolean implicaATaxista(String uid) {
        return uid != null && (uid.equals(taxistaId) || uid.equals(taxistaOfrecidoId));
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPasajeroId() { return pasajeroId; }
    public void setPasajeroId(String pasajeroId) { this.pasajeroId = pasajeroId; }
    public String getPasajeroNombre() { return pasajeroNombre; }
    public void setPasajeroNombre(String pasajeroNombre) { this.pasajeroNombre = pasajeroNombre; }
    public Ubicacion getOrigen() { return origen; }
    public void setOrigen(Ubicacion origen) { this.origen = origen; }
    public Ubicacion getDestino() { return destino; }
    public void setDestino(Ubicacion destino) { this.destino = destino; }
    public double getDistanciaMetros() { return distanciaMetros; }
    public void setDistanciaMetros(double distanciaMetros) { this.distanciaMetros = distanciaMetros; }
    public double getPrecioEstimado() { return precioEstimado; }
    public void setPrecioEstimado(double precioEstimado) { this.precioEstimado = precioEstimado; }
    public EstadoViaje getEstado() { return estado; }
    public void setEstado(EstadoViaje estado) { this.estado = estado; }
    public String getTaxistaOfrecidoId() { return taxistaOfrecidoId; }
    public void setTaxistaOfrecidoId(String taxistaOfrecidoId) { this.taxistaOfrecidoId = taxistaOfrecidoId; }
    public Date getOfertaExpira() { return ofertaExpira; }
    public void setOfertaExpira(Date ofertaExpira) { this.ofertaExpira = ofertaExpira; }
    public List<String> getTaxistasDescartados() { return taxistasDescartados; }
    public void setTaxistasDescartados(List<String> taxistasDescartados) {
        this.taxistasDescartados = taxistasDescartados != null ? taxistasDescartados : new ArrayList<>();
    }
    public String getTaxistaId() { return taxistaId; }
    public void setTaxistaId(String taxistaId) { this.taxistaId = taxistaId; }
    public String getTaxistaNombre() { return taxistaNombre; }
    public void setTaxistaNombre(String taxistaNombre) { this.taxistaNombre = taxistaNombre; }
    public String getTaxistaMatricula() { return taxistaMatricula; }
    public void setTaxistaMatricula(String taxistaMatricula) { this.taxistaMatricula = taxistaMatricula; }
    public Date getCreado() { return creado; }
    public void setCreado(Date creado) { this.creado = creado; }
    public Date getAceptado() { return aceptado; }
    public void setAceptado(Date aceptado) { this.aceptado = aceptado; }
    public Date getIniciado() { return iniciado; }
    public void setIniciado(Date iniciado) { this.iniciado = iniciado; }
    public Date getFinalizado() { return finalizado; }
    public void setFinalizado(Date finalizado) { this.finalizado = finalizado; }
}
