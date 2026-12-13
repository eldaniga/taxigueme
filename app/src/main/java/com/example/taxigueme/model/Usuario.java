package com.example.taxigueme.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/**
 * Perfil de una cuenta, guardado en Firestore en {@code users/{uid}}.
 *
 * <p>Como en la sesión 6, el documento se identifica con el UID de Firebase
 * Authentication (no con el correo), y las reglas solo dejan a cada persona
 * escribir su propio documento.</p>
 */
public class Usuario {

    @DocumentId
    private String uid;
    private String nombre;
    private String email;
    private Rol rol;
    /** Solo para taxistas: matrícula del vehículo que verá el pasajero. */
    private String matricula;
    /** Token de Firebase Cloud Messaging para enviarle notificaciones (commit 17). */
    private String fcmToken;
    @ServerTimestamp
    private Date creado;

    public Usuario() {
    }

    public Usuario(String nombre, String email, Rol rol) {
        this.nombre = nombre;
        this.email = email;
        this.rol = rol;
    }

    @Exclude
    public boolean esTaxista() {
        return rol == Rol.TAXISTA;
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
    public String getMatricula() { return matricula; }
    public void setMatricula(String matricula) { this.matricula = matricula; }
    public String getFcmToken() { return fcmToken; }
    public void setFcmToken(String fcmToken) { this.fcmToken = fcmToken; }
    public Date getCreado() { return creado; }
    public void setCreado(Date creado) { this.creado = creado; }
}
