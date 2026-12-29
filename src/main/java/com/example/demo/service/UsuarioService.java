package com.example.demo.service;

import com.example.demo.dto.UsuarioRequest;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.model.Usuario;
import com.example.demo.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioService {

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;

	@Transactional(readOnly = true)
	public List<UsuarioResponse> listarTodos() {
		return usuarioRepository.findAll().stream().map(this::mapearAResponse).toList();
	}

	@Transactional
	public UsuarioResponse crear(UsuarioRequest request) {
		if (usuarioRepository.findByUsernameAndActivoTrue(request.username().trim()).isPresent()) {
			throw new RuntimeException("El usuario '" + request.username() + "' ya existe");
		}

		String rolFormateado = request.rol().startsWith("ROLE_") ? request.rol().toUpperCase()
				: "ROLE_" + request.rol().toUpperCase();

		Usuario nuevo = Usuario.builder().username(request.username().trim())
				.password(passwordEncoder.encode(request.password())).nombreCompleto(request.nombreCompleto().trim())
				.rol(rolFormateado).activo(true).build();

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

	
	@Transactional
	public String generarCodigoRecuperacion(String username) {
		Usuario usuario = usuarioRepository.findByUsernameAndActivoTrue(username.trim())
				.orElseThrow(() -> new RuntimeException("No existe un usuario activo con ese nombre"));

		String codigo = String.format("%06d", new SecureRandom().nextInt(1000000));
		usuario.setResetToken(codigo);
		usuario.setResetTokenExpira(LocalDateTime.now().plusMinutes(10));
		usuarioRepository.save(usuario);

		System.out.println(">>> CÓDIGO DE RECUPERACIÓN PARA [" + usuario.getUsername() + "]: " + codigo);
		return codigo;
	}

	@Transactional
	public void restablecerConCodigo(String username, String codigo, String nuevaPassword) {
		if (nuevaPassword == null || nuevaPassword.trim().length() < 4) {
			throw new RuntimeException("La nueva contraseña debe tener al menos 4 caracteres");
		}

		Usuario usuario = usuarioRepository.findByUsernameAndActivoTrue(username.trim())
				.orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

		if (usuario.getResetToken() == null || !usuario.getResetToken().equals(codigo.trim())) {
			throw new RuntimeException("El código de verificación es incorrecto");
		}

		if (usuario.getResetTokenExpira() == null || LocalDateTime.now().isAfter(usuario.getResetTokenExpira())) {
			throw new RuntimeException("El código ha expirado. Solicita uno nuevo.");
		}

		usuario.setPassword(passwordEncoder.encode(nuevaPassword));
		usuario.setResetToken(null);
		usuario.setResetTokenExpira(null);
		usuarioRepository.save(usuario);
	}

	@Transactional
	public void cambiarPasswordPorAdmin(Long id, String nuevaPassword) {
		if (nuevaPassword == null || nuevaPassword.trim().length() < 4) {
			throw new RuntimeException("La contraseña debe tener al menos 4 caracteres");
		}
		Usuario usuario = usuarioRepository.findById(id)
				.orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

		usuario.setPassword(passwordEncoder.encode(nuevaPassword));
		usuarioRepository.save(usuario);
	}

	private UsuarioResponse mapearAResponse(Usuario u) {
		return new UsuarioResponse(u.getId(), u.getUsername(), u.getNombreCompleto(), u.getRol(), u.getActivo());
	}

}
