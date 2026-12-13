package com.example.taxigueme.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/**
 * Estado en vivo de un taxi, en Firestore en {@code taxis/{uid del taxista}}.
 *
 * <p>Lo escribe el móvil del taxista (posición y servicio) y lo leen los pasajeros
 * cercanos y la Cloud Function de asignación.</p>
 */
public class Taxi {

    @DocumentId
    private String uid;
    private String nombre;
    private String matricula;
    private EstadoTaxi estado = EstadoTaxi.FUERA_DE_SERVICIO;
    private Ubicacion ubicacion;
    /**
     * Desde cuándo está libre. Criterio de desempate de la asignación: entre dos taxis
     * igual de cerca, se elige el que lleva más tiempo esperando.
     */
    private Date libreDesde;
    /** Viaje que se le ha ofrecido o que está atendiendo. */
    private String viajeActualId;
    @ServerTimestamp
    private Date actualizado;

    public Taxi() {
    }

    /** Puede recibir una oferta: libre y con una posición conocida. */
    @Exclude
    public boolean estaDisponible() {
        return estado == EstadoTaxi.LIBRE && ubicacion != null;
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getMatricula() { return matricula; }
    public void setMatricula(String matricula) { this.matricula = matricula; }
    public EstadoTaxi getEstado() { return estado; }
    public void setEstado(EstadoTaxi estado) { this.estado = estado; }
    public Ubicacion getUbicacion() { return ubicacion; }
    public void setUbicacion(Ubicacion ubicacion) { this.ubicacion = ubicacion; }
    public Date getLibreDesde() { return libreDesde; }
    public void setLibreDesde(Date libreDesde) { this.libreDesde = libreDesde; }
    public String getViajeActualId() { return viajeActualId; }
    public void setViajeActualId(String viajeActualId) { this.viajeActualId = viajeActualId; }
    public Date getActualizado() { return actualizado; }
    public void setActualizado(Date actualizado) { this.actualizado = actualizado; }
}
