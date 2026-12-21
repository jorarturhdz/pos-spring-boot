package com.example.demo.config;

import com.example.demo.model.Usuario;
import com.example.demo.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (usuarioRepository.count() == 0) {
            usuarioRepository.save(Usuario.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("admin123"))
                    .nombreCompleto("Administrador General")
                    .rol("ROLE_ADMIN")
                    .build());

            usuarioRepository.save(Usuario.builder()
                    .username("cajero")
                    .password(passwordEncoder.encode("cajero123"))
                    .nombreCompleto("Cajero Turno Matutino")
                    .rol("ROLE_CAJERO")
                    .build());
        }
    }
}
