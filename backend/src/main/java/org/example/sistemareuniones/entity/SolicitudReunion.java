package org.example.sistemareuniones.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "solicitud_reunion")
@Data
public class SolicitudReunion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "alumno_id")
    private Usuario alumno;

    @ManyToOne
    @JoinColumn(name = "maestro_id")
    private Usuario maestro;

    @ManyToOne
    @JoinColumn(name = "asignatura_id")
    private Asignatura asignatura;

    private LocalDateTime fechaPropuesta;
    private String motivo;
    private String estado; // PENDIENTE, APROBADA, RECHAZADA
}
