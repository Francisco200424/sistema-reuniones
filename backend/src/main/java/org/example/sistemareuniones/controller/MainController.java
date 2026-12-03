package org.example.sistemareuniones.controller;

import org.example.sistemareuniones.entity.Usuario;
import org.example.sistemareuniones.repository.SolicitudRepository;
import org.example.sistemareuniones.repository.UsuarioRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MainController {

    private final UsuarioRepository usuarioRepository;
    private final SolicitudRepository solicitudRepository;

    public MainController(UsuarioRepository usuarioRepository, SolicitudRepository solicitudRepository) {
        this.usuarioRepository = usuarioRepository;
        this.solicitudRepository = solicitudRepository;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Usuario usuario = usuarioRepository.findByCorreo(userDetails.getUsername()).orElseThrow();
        model.addAttribute("usuario", usuario);

        if ("ADMIN".equals(usuario.getRol())) {
            return "redirect:/admin/usuarios";
        }
        if ("MAESTRO".equals(usuario.getRol())) {
            model.addAttribute("solicitudes", solicitudRepository.findByMaestro(usuario));
            return "maestrodashboard";
        }
        return "dashboard";
    }
}