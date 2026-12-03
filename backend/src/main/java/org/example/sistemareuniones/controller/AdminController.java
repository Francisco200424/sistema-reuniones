package org.example.sistemareuniones.controller;

import org.example.sistemareuniones.entity.Usuario;
import org.example.sistemareuniones.repository.UsuarioRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/usuarios")
public class AdminController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminController(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public String listarUsuarios(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        model.addAttribute("usuarios", usuarioRepository.findAll());
        model.addAttribute("adminActual", userDetails.getUsername());
        return "admin_usuarios";
    }

    @PostMapping("/crear")
    public String crearUsuario(@RequestParam String nombre,
                               @RequestParam String correo,
                               @RequestParam String password,
                               @RequestParam String rol,
                               RedirectAttributes redirectAttributes) {
        if (usuarioRepository.findByCorreo(correo).isPresent()) {
            redirectAttributes.addFlashAttribute("error", "El correo " + correo + " ya existe.");
            return "redirect:/admin/usuarios";
        }

        Usuario nuevo = new Usuario();
        nuevo.setNombre(nombre);
        nuevo.setCorreo(correo);
        nuevo.setPassword(passwordEncoder.encode(password));
        nuevo.setRol(rol);
        usuarioRepository.save(nuevo);

        redirectAttributes.addFlashAttribute("exito", "Usuario creado correctamente.");
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/cambiar-password")
    public String cambiarPassword(@RequestParam Long id,
                                  @RequestParam String nuevaPassword,
                                  RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findById(id).orElseThrow();
        usuario.setPassword(passwordEncoder.encode(nuevaPassword));
        usuarioRepository.save(usuario);

        redirectAttributes.addFlashAttribute("exito", "Contraseña actualizada para " + usuario.getNombre());
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/eliminar")
    public String eliminarUsuario(@AuthenticationPrincipal UserDetails userDetails,
                                  @RequestParam Long id,
                                  RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findById(id).orElseThrow();

        if (usuario.getCorreo().equals(userDetails.getUsername())) {
            redirectAttributes.addFlashAttribute("error", "No puedes eliminar tu propia cuenta de administrador.");
            return "redirect:/admin/usuarios";
        }

        usuarioRepository.delete(usuario);
        redirectAttributes.addFlashAttribute("exito", "Usuario eliminado.");
        return "redirect:/admin/usuarios";
    }
}