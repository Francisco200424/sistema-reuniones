package org.example.sistemareuniones.repository;

import org.example.sistemareuniones.entity.Reunion;
import org.example.sistemareuniones.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ReunionRepository extends JpaRepository<Reunion, Long> {

    // Busca las reuniones donde el alumno de la solicitud sea el usuario actual
    List<Reunion> findBySolicitud_Alumno(Usuario alumno);

    // Busca las reuniones donde el maestro de la solicitud sea el usuario actual
    List<Reunion> findBySolicitud_Maestro(Usuario maestro);
}