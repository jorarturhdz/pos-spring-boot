package com.example.demo.service;

import com.example.demo.dto.UsuarioRequest;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.model.Usuario;
import com.example.demo.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarTodos() {
        return usuarioRepository.findAll().stream()
                .map(this::mapearAResponse)
                .toList();
    }

    @Transactional
    public UsuarioResponse crear(UsuarioRequest request) {
        if (usuarioRepository.findByUsernameAndActivoTrue(request.username().trim()).isPresent()) {
            throw new RuntimeException("El usuario '" + request.username() + "' ya existe");
        }

        String rolFormateado = request.rol().startsWith("ROLE_") 
                ? request.rol().toUpperCase() 
                : "ROLE_" + request.rol().toUpperCase();

        Usuario nuevo = Usuario.builder()
                .username(request.username().trim())
                .password(passwordEncoder.encode(request.password()))
                .nombreCompleto(request.nombreCompleto().trim())
                .rol(rolFormateado)
                .activo(true)
                .build();

        return mapearAResponse(usuarioRepository.save(nuevo));
    }

    @Transactional
    public void cambiarEstado(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if ("admin".equalsIgnoreCase(usuario.getUsername())) {
            throw new RuntimeException("No se puede desactivar al administrador principal");
        }

        usuario.setActivo(!usuario.getActivo());
        usuarioRepository.save(usuario);
    }

    private UsuarioResponse mapearAResponse(Usuario u) {
        return new UsuarioResponse(
                u.getId(),
                u.getUsername(),
                u.getNombreCompleto(),
                u.getRol(),
                u.getActivo()
        );
    }
}
