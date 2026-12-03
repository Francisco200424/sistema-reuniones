package org.example.sistemareuniones.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "reunion")
public class Reunion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "enlaceoaula")
    private String enlaceoaula;

    private String estado; // Ejemplo: "PROGRAMADA", "CONCLUIDA", "CANCELADA"

    @Column(name = "fecha_hora")
    private LocalDateTime fechaHora;

    // Relación con la Solicitud de Reunión de la que proviene
    @OneToOne
    @JoinColumn(name = "solicitud_id", referencedColumnName = "id")
    private SolicitudReunion solicitud;

    // Relación bidireccional uno a uno con la Evaluación
    @OneToOne(mappedBy = "reunion", cascade = CascadeType.ALL)
    private Evaluacion evaluacion;

    // Constructor vacío requerido por JPA
    public Reunion() {
    }

    // Constructor con parámetros para mayor comodidad
    public Reunion(String enlaceoaula, String estado, LocalDateTime fechaHora, SolicitudReunion solicitud) {
        this.enlaceoaula = enlaceoaula;
        this.estado = estado;
        this.fechaHora = fechaHora;
        this.solicitud = solicitud;
    }

    // --- GETTERS AND SETTERS ---

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEnlaceoaula() {
        return enlaceoaula;
    }

    public void setEnlaceoaula(String enlaceoaula) {
        this.enlaceoaula = enlaceoaula;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }

    public SolicitudReunion getSolicitud() {
        return solicitud;
    }

    public void setSolicitud(SolicitudReunion solicitud) {
        this.solicitud = solicitud;
    }

    public Evaluacion getEvaluacion() {
        return evaluacion;
    }

    public void setEvaluacion(Evaluacion evaluacion) {
        this.evaluacion = evaluacion;
    }
}