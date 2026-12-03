package org.example.sistemareuniones.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "asignatura")
@Data
public class Asignatura {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private String codigo;
}