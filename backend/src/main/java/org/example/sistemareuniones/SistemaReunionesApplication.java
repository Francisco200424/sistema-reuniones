package org.example.sistemareuniones;

import org.example.sistemareuniones.entity.Usuario;
import org.example.sistemareuniones.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
public class SistemaReunionesApplication {

    public static void main(String[] args) {
        SpringApplication.run(SistemaReunionesApplication.class, args);
    }

    @Bean
    CommandLineRunner dataInitializer(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            // 1. Repara cualquier usuario que tenga el hash roto del schema.sql (incluido admin@univ.edu)
            usuarioRepository.findAll().forEach(u -> {
                if (u.getPassword().startsWith("$2a$10$X8O6gH/9eorK5vDqM7fWb")) {
                    u.setPassword(passwordEncoder.encode("password123"));
                    usuarioRepository.save(u);
                }
            });

            // 2. Inserta los usuarios base si no existen en la base de datos
            if (usuarioRepository.findByCorreo("admin@univ.edu").isEmpty()) {
                Usuario admin = new Usuario();
                admin.setNombre("Admin General");
                admin.setCorreo("admin@univ.edu");
                admin.setPassword(passwordEncoder.encode("password123"));
                admin.setRol("ADMIN");
                usuarioRepository.save(admin);
            }

            if (usuarioRepository.findByCorreo("juan@estudiante.edu").isEmpty()) {
                Usuario alumno = new Usuario();
                alumno.setNombre("Juan Estudiante");
                alumno.setCorreo("juan@estudiante.edu");
                alumno.setPassword(passwordEncoder.encode("password123"));
                alumno.setRol("ALUMNO");
                usuarioRepository.save(alumno);
            }

            if (usuarioRepository.findByCorreo("carlos@univ.edu").isEmpty()) {
                Usuario maestro = new Usuario();
                maestro.setNombre("Dr. Carlos Maestro");
                maestro.setCorreo("carlos@univ.edu");
                maestro.setPassword(passwordEncoder.encode("password123"));
                maestro.setRol("MAESTRO");
                usuarioRepository.save(maestro);
            }
        };
    }
}