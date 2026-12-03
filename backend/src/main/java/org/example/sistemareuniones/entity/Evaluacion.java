package org.example.sistemareuniones.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Entity
@Table(name = "evaluacion")
public class Evaluacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Min(value = 1, message = "La puntuación mínima es 1")
    @Max(value = 5, message = "La puntuación máxima es 5")
    @Column(nullable = false)
    private int puntuacion;

    @Column(columnDefinition = "TEXT")
    private String comentario;

    @OneToOne
    @JoinColumn(name = "reunion_id", referencedColumnName = "id", unique = true, nullable = false)
    private Reunion reunion;

    @ManyToOne
    @JoinColumn(name = "evaluador_id", referencedColumnName = "id", nullable = false)
    private Usuario evaluador;

    public Evaluacion() {
    }

    public Evaluacion(int puntuacion, String comentario, Reunion reunion, Usuario evaluador) {
        this.puntuacion = puntuacion;
        this.comentario = comentario;
        this.reunion = reunion;
        this.evaluador = evaluador;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public int getPuntuacion() { return puntuacion; }
    public void setPuntuacion(int puntuacion) { this.puntuacion = puntuacion; }

    public String getComentario() { return comentario; }
    public void setComentario(String comentario) { this.comentario = comentario; }

    public Reunion getReunion() { return reunion; }
    public void setReunion(Reunion reunion) { this.reunion = reunion; }

    public Usuario getEvaluador() { return evaluador; }
    public void setEvaluador(Usuario evaluador) { this.evaluador = evaluador; }
}