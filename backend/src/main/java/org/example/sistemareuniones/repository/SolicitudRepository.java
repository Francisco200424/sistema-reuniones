package org.example.sistemareuniones.repository;

import org.example.sistemareuniones.entity.SolicitudReunion;
import org.example.sistemareuniones.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SolicitudRepository extends JpaRepository<SolicitudReunion, Long> {
    List<SolicitudReunion> findByAlumno(Usuario alumno);
    List<SolicitudReunion> findByMaestro(Usuario maestro);
}