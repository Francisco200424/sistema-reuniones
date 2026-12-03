package org.example.sistemareuniones.controller;

import org.example.sistemareuniones.entity.*;
import org.example.sistemareuniones.repository.*;
import org.example.sistemareuniones.service.ReunionService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Controller
@RequestMapping("/reuniones")
public class ReunionController {

    private final ReunionRepository reunionRepository;
    private final SolicitudRepository solicitudRepository;
    private final UsuarioRepository usuarioRepository;
    private final AsignaturaRepository asignaturaRepository;
    private final ReunionService reunionService;
    private final EvaluacionRepository evaluacionRepository;
    private final DisponibilidadRepository disponibilidadRepository;

    public ReunionController(ReunionRepository reunionRepository, SolicitudRepository solicitudRepository,
                             UsuarioRepository usuarioRepository, AsignaturaRepository asignaturaRepository,
                             ReunionService reunionService, EvaluacionRepository evaluacionRepository,
                             DisponibilidadRepository disponibilidadRepository) {
        this.reunionRepository = reunionRepository;
        this.solicitudRepository = solicitudRepository;
        this.usuarioRepository = usuarioRepository;
        this.asignaturaRepository = asignaturaRepository;
        this.reunionService = reunionService;
        this.evaluacionRepository = evaluacionRepository;
        this.disponibilidadRepository = disponibilidadRepository;
    }

    @GetMapping
    public String listar(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Usuario usuario = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();

        if ("MAESTRO".equals(usuario.getRol())) {
            model.addAttribute("reuniones", reunionRepository.findBySolicitud_Maestro(usuario));
            model.addAttribute("solicitudes", solicitudRepository.findByMaestro(usuario));
        } else {
            model.addAttribute("reuniones", reunionRepository.findBySolicitud_Alumno(usuario));
            model.addAttribute("solicitudes", solicitudRepository.findByAlumno(usuario));
        }

        model.addAttribute("rol", usuario.getRol());
        return "reuniones";
    }

    @GetMapping("/agendar")
    public String mostrarAgendarForm(Model model) {
        model.addAttribute("maestros", usuarioRepository.findByRol("MAESTRO"));
        model.addAttribute("asignaturas", asignaturaRepository.findAll());
        model.addAttribute("disponibilidades", disponibilidadRepository.findAll());
        return "agendar";
    }

    @PostMapping("/disponibilidad/agregar")
    public String agregarDisponibilidad(@AuthenticationPrincipal UserDetails userDetails,
                                        @RequestParam String diaSemana,
                                        @RequestParam String horaInicio,
                                        @RequestParam String horaFin) {
        Usuario maestro = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();

        Disponibilidad disp = new Disponibilidad();
        disp.setMaestro(maestro);
        disp.setDiaSemana(diaSemana);
        disp.setHoraInicio(LocalTime.parse(horaInicio));
        disp.setHoraFin(LocalTime.parse(horaFin));

        disponibilidadRepository.save(disp);
        return "redirect:/reuniones";
    }

    @PostMapping("/agendar")
    public String guardarSolicitud(@AuthenticationPrincipal UserDetails userDetails,
                                   @RequestParam Long maestroId,
                                   @RequestParam Long asignaturaId,
                                   @RequestParam String fecha,
                                   @RequestParam String motivo,
                                   Model model) {

        Usuario alumno = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();
        Usuario maestro = usuarioRepository.findById(maestroId).orElseThrow();
        LocalDateTime fechaPropuesta = LocalDateTime.parse(fecha);

        String[] diasEspanol = {"", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};
        String diaElegido = diasEspanol[fechaPropuesta.getDayOfWeek().getValue()];
        LocalTime horaElegida = fechaPropuesta.toLocalTime();

        List<Disponibilidad> disponibilidadesMaestro = disponibilidadRepository.findByMaestro(maestro);

        boolean horarioValido = false;
        if (disponibilidadesMaestro.isEmpty()) {
            horarioValido = true;
        } else {
            for (Disponibilidad d : disponibilidadesMaestro) {
                if (normalizarTexto(d.getDiaSemana()).equalsIgnoreCase(normalizarTexto(diaElegido)) &&
                        !horaElegida.isBefore(d.getHoraInicio()) &&
                        !horaElegida.isAfter(d.getHoraFin())) {
                    horarioValido = true;
                    break;
                }
            }
        }

        if (!horarioValido) {
            model.addAttribute("maestros", usuarioRepository.findByRol("MAESTRO"));
            model.addAttribute("asignaturas", asignaturaRepository.findAll());
            model.addAttribute("disponibilidades", disponibilidadRepository.findAll());
            model.addAttribute("error", "❌ El maestro elegido no atiende los " + diaElegido + " a las " + horaElegida + ". Revisa sus horarios disponibles abajo.");
            return "agendar";
        }

        try {
            SolicitudReunion solicitud = new SolicitudReunion();
            solicitud.setAlumno(alumno);
            solicitud.setMaestro(maestro);
            solicitud.setAsignatura(asignaturaRepository.findById(asignaturaId).orElseThrow());
            solicitud.setFechaPropuesta(fechaPropuesta);
            solicitud.setMotivo(motivo);

            reunionService.crearSolicitud(solicitud);
        } catch (IllegalArgumentException e) {
            model.addAttribute("maestros", usuarioRepository.findByRol("MAESTRO"));
            model.addAttribute("asignaturas", asignaturaRepository.findAll());
            model.addAttribute("disponibilidades", disponibilidadRepository.findAll());
            model.addAttribute("error", "❌ " + e.getMessage());
            return "agendar";
        }

        return "redirect:/reuniones";
    }

    @PostMapping("/procesar")
    public String procesar(@RequestParam Long solicitudId,
                           @RequestParam String estado,
                           @RequestParam(required = false, defaultValue = "Aula Virtual") String aula) {
        reunionService.procesarSolicitud(solicitudId, estado, aula);
        return "redirect:/reuniones";
    }

    @PostMapping("/evaluar")
    @Transactional
    public String evaluarReunion(@AuthenticationPrincipal UserDetails userDetails,
                                 @RequestParam Long reunionId,
                                 @RequestParam int puntuacion,
                                 @RequestParam String comentario) {
        Usuario evaluador = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();
        Reunion reunion = reunionRepository.findById(reunionId).orElseThrow();

        Evaluacion evaluacion = new Evaluacion();
        evaluacion.setReunion(reunion);
        evaluacion.setEvaluador(evaluador);
        evaluacion.setPuntuacion(puntuacion);
        evaluacion.setComentario(comentario);

        evaluacionRepository.save(evaluacion);

        reunion.setEstado("CONCLUIDA");
        reunionRepository.save(reunion);

        return "redirect:/reuniones";
    }

    @PostMapping("/cancelar")
    @Transactional
    public String cancelarReunion(@RequestParam Long reunionId) {
        Reunion reunion = reunionRepository.findById(reunionId).orElseThrow();
        reunion.setEstado("CANCELADA");
        reunionRepository.save(reunion);
        return "redirect:/reuniones";
    }

    private String normalizarTexto(String texto) {
        if (texto == null) return "";
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
}