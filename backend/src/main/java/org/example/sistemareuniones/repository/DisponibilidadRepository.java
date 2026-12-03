package org.example.sistemareuniones.repository;

import org.example.sistemareuniones.entity.Disponibilidad;
import org.example.sistemareuniones.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DisponibilidadRepository extends JpaRepository<Disponibilidad, Long> {
    List<Disponibilidad> findByMaestro(Usuario maestro);
}