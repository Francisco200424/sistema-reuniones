package org.example.sistemareuniones.service;

import org.example.sistemareuniones.entity.Reunion;
import org.example.sistemareuniones.entity.SolicitudReunion;
import org.example.sistemareuniones.repository.ReunionRepository;
import org.example.sistemareuniones.repository.SolicitudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ReunionService {

    private final SolicitudRepository solicitudRepository;
    private final ReunionRepository reunionRepository;

    public ReunionService(SolicitudRepository solicitudRepository, ReunionRepository reunionRepository) {
        this.solicitudRepository = solicitudRepository;
        this.reunionRepository = reunionRepository;
    }

    @Transactional
    public SolicitudReunion crearSolicitud(SolicitudReunion solicitud) {
        if (solicitud.getFechaPropuesta().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("La fecha de reunión no puede ser en el pasado.");
        }
        solicitud.setEstado("PENDIENTE");
        return solicitudRepository.save(solicitud);
    }

    @Transactional
    public void procesarSolicitud(Long solicitudId, String nuevoEstado, String aulaOEnlace) {
        SolicitudReunion solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));

        boolean esAprobada = "APROBADA".equalsIgnoreCase(nuevoEstado) || "ACEPTADA".equalsIgnoreCase(nuevoEstado);
        String estadoNormalizado = esAprobada ? "APROBADA" : "RECHAZADA";

        solicitud.setEstado(estadoNormalizado);
        solicitudRepository.save(solicitud);

        if (esAprobada) {
            Reunion reunion = new Reunion();
            reunion.setSolicitud(solicitud);
            reunion.setFechaHora(solicitud.getFechaPropuesta());
            reunion.setEnlaceoaula(aulaOEnlace);
            reunion.setEstado("PROGRAMADA");
            reunionRepository.save(reunion);
        }
    }
}