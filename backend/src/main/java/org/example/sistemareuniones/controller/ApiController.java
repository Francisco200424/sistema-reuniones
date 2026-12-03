package org.example.sistemareuniones.controller;

import org.example.sistemareuniones.entity.*;
import org.example.sistemareuniones.repository.*;
import org.example.sistemareuniones.service.ReunionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.text.Normalizer;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@RestController
@RequestMapping("/api")
@SuppressWarnings({"rawtypes", "unchecked"})
public class ApiController {

    private final UsuarioRepository usuarioRepository;
    private final ReunionRepository reunionRepository;
    private final SolicitudRepository solicitudRepository;
    private final AsignaturaRepository asignaturaRepository;
    private final DisponibilidadRepository disponibilidadRepository;
    private final EvaluacionRepository evaluacionRepository;
    private final ReunionService reunionService;
    private final PasswordEncoder passwordEncoder;

    public ApiController(UsuarioRepository usuarioRepository, ReunionRepository reunionRepository,
                         SolicitudRepository solicitudRepository, AsignaturaRepository asignaturaRepository,
                         DisponibilidadRepository disponibilidadRepository, EvaluacionRepository evaluacionRepository,
                         ReunionService reunionService, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.reunionRepository = reunionRepository;
        this.solicitudRepository = solicitudRepository;
        this.asignaturaRepository = asignaturaRepository;
        this.disponibilidadRepository = disponibilidadRepository;
        this.evaluacionRepository = evaluacionRepository;
        this.reunionService = reunionService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/me")
    public Map me(@AuthenticationPrincipal UserDetails userDetails) {
        Usuario u = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();
        Map res = new HashMap();
        res.put("id", u.getId());
        res.put("nombre", u.getNombre());
        res.put("correo", u.getCorreo());
        res.put("rol", u.getRol());
        return res;
    }

    @GetMapping("/reuniones")
    public Map listarReuniones(@AuthenticationPrincipal UserDetails userDetails) {
        Usuario u = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();
        List<Reunion> reuniones = "MAESTRO".equals(u.getRol())
                ? reunionRepository.findBySolicitud_Maestro(u)
                : reunionRepository.findBySolicitud_Alumno(u);
        List<SolicitudReunion> solicitudes = "MAESTRO".equals(u.getRol())
                ? solicitudRepository.findByMaestro(u)
                : solicitudRepository.findByAlumno(u);

        List reunionesDto = new ArrayList();
        for (Reunion r : reuniones) {
            Map m = new HashMap();
            m.put("id", r.getId());
            m.put("estado", r.getEstado());
            m.put("aulaEnlace", r.getEnlaceoaula());
            m.put("asignatura", r.getSolicitud().getAsignatura().getNombre());
            m.put("alumno", r.getSolicitud().getAlumno().getNombre());
            m.put("maestro", r.getSolicitud().getMaestro().getNombre());
            m.put("fecha", r.getSolicitud().getFechaPropuesta().toString());
            reunionesDto.add(m);
        }

        List solicitudesDto = new ArrayList();
        for (SolicitudReunion s : solicitudes) {
            Map m = new HashMap();
            m.put("id", s.getId());
            m.put("estado", s.getEstado());
            m.put("motivo", s.getMotivo());
            m.put("fechaPropuesta", s.getFechaPropuesta().toString());
            m.put("asignatura", s.getAsignatura().getNombre());
            m.put("alumno", s.getAlumno().getNombre());
            m.put("maestro", s.getMaestro().getNombre());
            solicitudesDto.add(m);
        }

        Map respuesta = new HashMap();
        respuesta.put("reuniones", reunionesDto);
        respuesta.put("solicitudes", solicitudesDto);
        return respuesta;
    }

    @GetMapping("/catalogos")
    public Map catalogos() {
        List maestros = new ArrayList();
        for (Usuario m : usuarioRepository.findByRol("MAESTRO")) {
            Map item = new HashMap();
            item.put("id", m.getId());
            item.put("nombre", m.getNombre());
            item.put("correo", m.getCorreo());
            maestros.add(item);
        }

        List asignaturas = new ArrayList();
        for (Asignatura a : asignaturaRepository.findAll()) {
            Map item = new HashMap();
            item.put("id", a.getId());
            item.put("nombre", a.getNombre());
            asignaturas.add(item);
        }

        List disps = new ArrayList();
        for (Disponibilidad d : disponibilidadRepository.findAll()) {
            Map item = new HashMap();
            item.put("id", d.getId());
            item.put("maestroId", d.getMaestro().getId());
            item.put("maestroNombre", d.getMaestro().getNombre());
            item.put("diaSemana", d.getDiaSemana());
            item.put("horaInicio", d.getHoraInicio().toString());
            item.put("horaFin", d.getHoraFin().toString());
            disps.add(item);
        }

        Map respuesta = new HashMap();
        respuesta.put("maestros", maestros);
        respuesta.put("asignaturas", asignaturas);
        respuesta.put("disponibilidades", disps);
        return respuesta;
    }

    @PostMapping("/reuniones/agendar")
    public ResponseEntity<?> agendarReunion(@RequestBody Map<String, Object> body,
                                            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Usuario alumno = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();
            if (!"ALUMNO".equals(alumno.getRol())) {
                return ResponseEntity.status(403).body(Map.of("error", "Solo los alumnos pueden solicitar reuniones."));
            }

            if (body.get("maestroId") == null || body.get("asignaturaId") == null || body.get("fecha") == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Todos los campos son obligatorios."));
            }

            Long maestroId = Long.parseLong(body.get("maestroId").toString());
            Long asignaturaId = Long.parseLong(body.get("asignaturaId").toString());
            String fechaStr = body.get("fecha").toString();
            String motivo = body.get("motivo") != null ? body.get("motivo").toString().trim() : "";

            if (motivo.length() < 10) {
                return ResponseEntity.badRequest().body(Map.of("error", "El motivo debe tener al menos 10 caracteres."));
            }

            LocalDateTime fechaPropuesta = LocalDateTime.parse(fechaStr);
            if (fechaPropuesta.isBefore(LocalDateTime.now().plusMinutes(15))) {
                return ResponseEntity.badRequest().body(Map.of("error", "La fecha debe ser al menos 15 minutos en el futuro."));
            }

            Usuario maestro = usuarioRepository.findById(maestroId)
                    .orElseThrow(() -> new RuntimeException("Maestro no encontrado"));
            Asignatura asignatura = asignaturaRepository.findById(asignaturaId)
                    .orElseThrow(() -> new RuntimeException("Asignatura no encontrada"));

            // 1. Validar que coincida con la disponibilidad del maestro
            String diaSemana = obtenerDiaEspanol(fechaPropuesta.getDayOfWeek());
            LocalTime horaPropuesta = fechaPropuesta.toLocalTime();

            List<Disponibilidad> dispsMaestro = disponibilidadRepository.findAll().stream()
                    .filter(d -> d.getMaestro().getId().equals(maestroId))
                    .toList();

            boolean dentroDeHorario = dispsMaestro.stream().anyMatch(d -> {
                if (!normalizarTexto(d.getDiaSemana()).equalsIgnoreCase(normalizarTexto(diaSemana))) return false;
                LocalTime inicio = LocalTime.parse(d.getHoraInicio().toString());
                LocalTime fin = LocalTime.parse(d.getHoraFin().toString());
                LocalTime limiteUltimoTurno = fin.minusMinutes(30);
                return !horaPropuesta.isBefore(inicio) && !horaPropuesta.isAfter(limiteUltimoTurno);
            });

            if (!dentroDeHorario) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "La hora elegida debe estar dentro del horario del maestro (" + diaSemana + ") y dejar al menos 30 minutos antes de su hora de salida."
                ));
            }

            // 2. Validar que el maestro no tenga otra reunión programada a esa misma hora (+/- 30 min)
            boolean choqueMaestro = reunionRepository.findBySolicitud_Maestro(maestro).stream()
                    .filter(r -> "PROGRAMADA".equals(r.getEstado()))
                    .anyMatch(r -> Math.abs(Duration.between(r.getSolicitud().getFechaPropuesta(), fechaPropuesta).toMinutes()) < 30);

            if (choqueMaestro) {
                return ResponseEntity.badRequest().body(Map.of("error", "El maestro ya tiene una reunión programada en ese horario."));
            }

            // 3. Validar que el alumno no tenga otra reunión programada a esa misma hora (+/- 30 min)
            boolean choqueAlumno = reunionRepository.findBySolicitud_Alumno(alumno).stream()
                    .filter(r -> "PROGRAMADA".equals(r.getEstado()))
                    .anyMatch(r -> Math.abs(Duration.between(r.getSolicitud().getFechaPropuesta(), fechaPropuesta).toMinutes()) < 30);

            if (choqueAlumno) {
                return ResponseEntity.badRequest().body(Map.of("error", "Ya tienes otra reunión programada en ese mismo horario."));
            }

            // 4. Validar que el alumno no tenga duplicada una solicitud pendiente con el mismo maestro y asignatura
            boolean duplicada = solicitudRepository.findByAlumno(alumno).stream()
                    .anyMatch(s -> s.getMaestro().getId().equals(maestroId)
                            && s.getAsignatura().getId().equals(asignaturaId)
                            && "PENDIENTE".equals(s.getEstado()));

            if (duplicada) {
                return ResponseEntity.badRequest().body(Map.of("error", "Ya tienes una solicitud pendiente con este maestro para esa asignatura."));
            }

            SolicitudReunion sol = new SolicitudReunion();
            sol.setAlumno(alumno);
            sol.setMaestro(maestro);
            sol.setAsignatura(asignatura);
            sol.setFechaPropuesta(fechaPropuesta);
            sol.setMotivo(motivo);
            sol.setEstado("PENDIENTE");
            solicitudRepository.save(sol);

            return ResponseEntity.ok(Map.of("mensaje", "Solicitud enviada correctamente"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Error al procesar solicitud: " + e.getMessage()));
        }
    }

    @PostMapping("/disponibilidad")
    public ResponseEntity<?> guardarDisponibilidad(@RequestBody Map<String, String> body,
                                                   @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Usuario maestro = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();
            if (!"MAESTRO".equals(maestro.getRol())) {
                return ResponseEntity.status(403).body(Map.of("error", "Solo los maestros pueden registrar disponibilidad."));
            }

            String dia = body.get("diaSemana");
            if (dia == null || dia.isBlank() || body.get("horaInicio") == null || body.get("horaFin") == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Todos los campos de horario son obligatorios."));
            }

            LocalTime inicio = LocalTime.parse(body.get("horaInicio"));
            LocalTime fin = LocalTime.parse(body.get("horaFin"));

            if (!inicio.isBefore(fin)) {
                return ResponseEntity.badRequest().body(Map.of("error", "La hora de inicio debe ser menor a la hora de fin."));
            }

            if (Duration.between(inicio, fin).toMinutes() < 30) {
                return ResponseEntity.badRequest().body(Map.of("error", "El bloque de atención debe durar al menos 30 minutos."));
            }

            // Validar que no se cruce con otro horario del mismo maestro ese mismo día
            boolean solapado = disponibilidadRepository.findAll().stream()
                    .filter(d -> d.getMaestro().getId().equals(maestro.getId()))
                    .filter(d -> normalizarTexto(d.getDiaSemana()).equalsIgnoreCase(normalizarTexto(dia)))
                    .anyMatch(d -> {
                        LocalTime dIni = LocalTime.parse(d.getHoraInicio().toString());
                        LocalTime dFin = LocalTime.parse(d.getHoraFin().toString());
                        return inicio.isBefore(dFin) && fin.isAfter(dIni);
                    });

            if (solapado) {
                return ResponseEntity.badRequest().body(Map.of("error", "Este horario se cruza con otro bloque que ya tienes registrado el " + dia + "."));
            }

            Disponibilidad disp = new Disponibilidad();
            disp.setMaestro(maestro);
            disp.setDiaSemana(dia);
            disp.setHoraInicio(inicio);
            disp.setHoraFin(fin);
            disponibilidadRepository.save(disp);

            return ResponseEntity.ok(Map.of("mensaje", "Disponibilidad registrada"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Error al guardar disponibilidad: " + e.getMessage()));
        }
    }

    @DeleteMapping("/disponibilidad/{id}")
    public ResponseEntity<?> eliminarDisponibilidad(@PathVariable Long id,
                                                    @AuthenticationPrincipal UserDetails userDetails) {
        Usuario maestro = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();
        Disponibilidad disp = disponibilidadRepository.findById(id).orElseThrow();
        if (!disp.getMaestro().getId().equals(maestro.getId())) {
            return ResponseEntity.status(403).body(Map.of("error", "No puedes eliminar horarios de otro maestro."));
        }
        disponibilidadRepository.delete(disp);
        return ResponseEntity.ok(Map.of("mensaje", "Horario eliminado"));
    }

    @PostMapping("/solicitudes/{id}/procesar")
    public ResponseEntity<?> procesar(@PathVariable Long id,
                                      @RequestBody Map body,
                                      @AuthenticationPrincipal UserDetails userDetails) {
        Usuario maestro = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();
        if (!"MAESTRO".equals(maestro.getRol())) {
            return ResponseEntity.status(403).body(Map.of("error", "Solo los maestros pueden procesar solicitudes."));
        }

        SolicitudReunion sol = solicitudRepository.findById(id).orElseThrow();
        if (!sol.getMaestro().getId().equals(maestro.getId())) {
            return ResponseEntity.status(403).body(Map.of("error", "No puedes procesar solicitudes de otro maestro."));
        }

        if (!"PENDIENTE".equals(sol.getEstado())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Esta solicitud ya fue procesada."));
        }

        String estado = body.get("estado") != null ? body.get("estado").toString() : "";
        String aula = body.get("aula") != null ? body.get("aula").toString().trim() : "";

        if ("ACEPTADA".equals(estado)) {
            if (aula.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Debes indicar el aula o enlace de reunión antes de aceptar."));
            }
            if (sol.getFechaPropuesta().isBefore(LocalDateTime.now())) {
                return ResponseEntity.badRequest().body(Map.of("error", "La fecha propuesta ya expiró. Rechaza esta solicitud."));
            }
        }

        reunionService.procesarSolicitud(id, estado, aula);
        return ResponseEntity.ok(Map.of("mensaje", "Solicitud procesada"));
    }

    @PostMapping("/reuniones/{id}/evaluar")
    @Transactional
    public ResponseEntity<?> evaluar(@AuthenticationPrincipal UserDetails userDetails,
                                     @PathVariable Long id,
                                     @RequestBody Map body) {
        Usuario evaluador = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();
        if (!"ALUMNO".equals(evaluador.getRol())) {
            return ResponseEntity.status(403).body(Map.of("error", "Solo los alumnos pueden evaluar la reunión."));
        }

        Reunion reunion = reunionRepository.findById(id).orElseThrow();
        if (!reunion.getSolicitud().getAlumno().getId().equals(evaluador.getId())) {
            return ResponseEntity.status(403).body(Map.of("error", "No puedes evaluar una reunión de otro alumno."));
        }

        if (!"PROGRAMADA".equals(reunion.getEstado())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Solo se pueden evaluar reuniones en estado PROGRAMADA."));
        }

        int puntuacion = body.get("puntuacion") != null ? Integer.parseInt(body.get("puntuacion").toString()) : 5;
        String comentario = body.get("comentario") != null ? body.get("comentario").toString().trim() : "";

        if (puntuacion < 1 || puntuacion > 5) {
            return ResponseEntity.badRequest().body(Map.of("error", "La puntuación debe estar entre 1 y 5."));
        }
        if (comentario.length() < 3) {
            return ResponseEntity.badRequest().body(Map.of("error", "El comentario de evaluación es obligatorio."));
        }

        Evaluacion ev = new Evaluacion();
        ev.setReunion(reunion);
        ev.setEvaluador(evaluador);
        ev.setPuntuacion(puntuacion);
        ev.setComentario(comentario);
        evaluacionRepository.save(ev);

        reunion.setEstado("CONCLUIDA");
        reunionRepository.save(reunion);
        return ResponseEntity.ok(Map.of("mensaje", "Evaluación registrada"));
    }

    @PostMapping("/reuniones/{id}/cancelar")
    @Transactional
    public ResponseEntity<?> cancelar(@PathVariable Long id,
                                      @AuthenticationPrincipal UserDetails userDetails) {
        Usuario u = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();
        Reunion reunion = reunionRepository.findById(id).orElseThrow();

        boolean esParticipante = reunion.getSolicitud().getAlumno().getId().equals(u.getId())
                || reunion.getSolicitud().getMaestro().getId().equals(u.getId());
        if (!esParticipante) {
            return ResponseEntity.status(403).body(Map.of("error", "No tienes permiso para cancelar esta reunión."));
        }

        if (!"PROGRAMADA".equals(reunion.getEstado())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Solo se pueden cancelar reuniones programadas."));
        }

        reunion.setEstado("CANCELADA");
        reunionRepository.save(reunion);
        return ResponseEntity.ok(Map.of("mensaje", "Reunión cancelada"));
    }

    @GetMapping("/admin/usuarios")
    public List listarUsuarios() {
        List lista = new ArrayList();
        for (Usuario u : usuarioRepository.findAll()) {
            Map item = new HashMap();
            item.put("id", u.getId());
            item.put("nombre", u.getNombre());
            item.put("correo", u.getCorreo());
            item.put("rol", u.getRol());
            lista.add(item);
        }
        return lista;
    }

    @PostMapping("/admin/usuarios")
    public ResponseEntity<?> crearUsuario(@RequestBody Map body) {
        String nombre = body.get("nombre") != null ? body.get("nombre").toString().trim() : "";
        String correo = body.get("correo") != null ? body.get("correo").toString().trim().toLowerCase() : "";
        String pass = body.get("password") != null ? body.get("password").toString() : "";
        String rol = body.get("rol") != null ? body.get("rol").toString() : "";

        if (nombre.length() < 3) {
            return ResponseEntity.badRequest().body(Map.of("error", "El nombre debe tener al menos 3 caracteres."));
        }
        if (!correo.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            return ResponseEntity.badRequest().body(Map.of("error", "Formato de correo inválido."));
        }
        if (pass.length() < 6) {
            return ResponseEntity.badRequest().body(Map.of("error", "La contraseña debe tener al menos 6 caracteres."));
        }
        if (!List.of("ALUMNO", "MAESTRO", "ADMIN").contains(rol)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Rol inválido."));
        }
        if (usuarioRepository.findByCorreo(correo).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("error", "El correo ya existe."));
        }

        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setCorreo(correo);
        u.setPassword(passwordEncoder.encode(pass));
        u.setRol(rol);
        usuarioRepository.save(u);
        return ResponseEntity.ok(Map.of("mensaje", "Usuario creado"));
    }

    @PutMapping("/admin/usuarios/{id}")
    public ResponseEntity<?> editarUsuario(@AuthenticationPrincipal UserDetails userDetails,
                                           @PathVariable Long id,
                                           @RequestBody Map body) {
        Usuario adminActual = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();
        if (!"ADMIN".equals(adminActual.getRol())) {
            return ResponseEntity.status(403).body(Map.of("error", "Acceso denegado."));
        }

        Usuario u = usuarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        String nombre = body.get("nombre") != null ? body.get("nombre").toString().trim() : "";
        String correo = body.get("correo") != null ? body.get("correo").toString().trim().toLowerCase() : "";
        String rol = body.get("rol") != null ? body.get("rol").toString().trim() : u.getRol();

        if (nombre.length() < 3) {
            return ResponseEntity.badRequest().body(Map.of("error", "El nombre debe tener al menos 3 caracteres."));
        }
        if (!correo.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            return ResponseEntity.badRequest().body(Map.of("error", "Formato de correo inválido."));
        }
        if (!List.of("ALUMNO", "MAESTRO", "ADMIN").contains(rol)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Rol inválido."));
        }

        // Validar que el correo no pertenezca a otro usuario diferente
        Optional<Usuario> existente = usuarioRepository.findByCorreo(correo);
        if (existente.isPresent() && !existente.get().getId().equals(id)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Ese correo ya está registrado por otro usuario."));
        }

        // Evitar que el admin logueado se quite su propio rol ADMIN o cambie su correo de sesión sin aviso
        if (u.getCorreo().equals(userDetails.getUsername()) && !"ADMIN".equals(rol)) {
            return ResponseEntity.badRequest().body(Map.of("error", "No puedes quitarte tu propio rol de Administrador."));
        }

        u.setNombre(nombre);
        u.setCorreo(correo);
        u.setRol(rol);
        usuarioRepository.save(u);

        return ResponseEntity.ok(Map.of("mensaje", "Usuario actualizado correctamente"));
    }

    @PutMapping("/admin/usuarios/{id}/password")
    public ResponseEntity<?> cambiarPassword(@PathVariable Long id, @RequestBody Map body) {
        String nueva = body.get("nuevaPassword") != null ? body.get("nuevaPassword").toString() : "";
        if (nueva.length() < 6) {
            return ResponseEntity.badRequest().body(Map.of("error", "La nueva contraseña debe tener al menos 6 caracteres."));
        }
        Usuario u = usuarioRepository.findById(id).orElseThrow();
        u.setPassword(passwordEncoder.encode(nueva));
        usuarioRepository.save(u);
        return ResponseEntity.ok(Map.of("mensaje", "Contraseña actualizada"));
    }

    @DeleteMapping("/admin/usuarios/{id}")
    public ResponseEntity<?> eliminarUsuario(@AuthenticationPrincipal UserDetails userDetails, @PathVariable Long id) {
        Usuario u = usuarioRepository.findById(id).orElseThrow();
        if (u.getCorreo().equals(userDetails.getUsername())) {
            return ResponseEntity.badRequest().body(Map.of("error", "No puedes eliminar tu propia cuenta."));
        }
        usuarioRepository.delete(u);
        return ResponseEntity.ok(Map.of("mensaje", "Usuario eliminado"));
    }

    private String obtenerDiaEspanol(DayOfWeek day) {
        return switch (day) {
            case MONDAY -> "Lunes";
            case TUESDAY -> "Martes";
            case WEDNESDAY -> "Miércoles";
            case THURSDAY -> "Jueves";
            case FRIDAY -> "Viernes";
            case SATURDAY -> "Sábado";
            case SUNDAY -> "Domingo";
        };
    }

    private String normalizarTexto(String texto) {
        if (texto == null) return "";
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .trim();
    }
}