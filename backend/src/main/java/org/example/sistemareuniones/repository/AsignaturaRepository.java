package org.example.sistemareuniones.repository;

import org.example.sistemareuniones.entity.Asignatura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AsignaturaRepository extends JpaRepository<Asignatura, Long> {
    // Al heredar de JpaRepository, Spring Data JPA inyecta automáticamente
    // los métodos findAll(), findById(), save(), delete(), etc.
}