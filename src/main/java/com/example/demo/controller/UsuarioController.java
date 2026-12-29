package com.example.demo.controller;

import com.example.demo.dto.UsuarioRequest;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> obtenerUsuarioActual(Authentication auth) {
        String rol = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .findFirst()
                .orElse("ROLE_CAJERO");

        List<String> permisos = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("PERM_"))
                .toList();

        return ResponseEntity.ok(Map.of(
                "username", auth.getName(),
                "rol", rol,
                "permisos", permisos
        ));
    }


    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listarTodos() {
        return ResponseEntity.ok(usuarioService.listarTodos());
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> crear(@Valid @RequestBody UsuarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crear(request));
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<Void> cambiarEstado(@PathVariable Long id) {
        usuarioService.cambiarEstado(id);
        return ResponseEntity.noContent().build();
    }
    
    @PostMapping("/recuperar/solicitar")
    public ResponseEntity<Map<String, String>> solicitarRecuperacion(@RequestBody Map<String, String> body) {
        usuarioService.generarCodigoRecuperacion(body.getOrDefault("username", ""));        
        return ResponseEntity.ok(Map.of(
                "mensaje", "Código génerado en el servidor (válido por 10 min). Solicitalo al administrador."
        ));
    }

    @PostMapping("/recuperar/confirmar")
    public ResponseEntity<Map<String, String>> confirmarRecuperacion(@RequestBody Map<String, String> body) {
        usuarioService.restablecerConCodigo(
                body.getOrDefault("username", ""),
                body.getOrDefault("codigo", ""),
                body.getOrDefault("nuevaPassword", "")
        );
        return ResponseEntity.ok(Map.of("mensaje", "Contraseña actualizada correctamente"));
    }

    @PatchMapping("/{id}/password")
    public ResponseEntity<Void> cambiarPasswordAdmin(@PathVariable Long id, @RequestBody Map<String, String> body) {
        usuarioService.cambiarPasswordPorAdmin(id, body.get("nuevaPassword"));
        return ResponseEntity.noContent().build();
    }

}
