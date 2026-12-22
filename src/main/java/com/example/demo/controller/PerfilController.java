package com.example.demo.controller;

import com.example.demo.model.Perfil;
import com.example.demo.repository.PerfilRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/perfiles")
@RequiredArgsConstructor
public class PerfilController {

    private final PerfilRepository perfilRepository;

    @GetMapping
    public ResponseEntity<List<Perfil>> listarTodos() {
        return ResponseEntity.ok(perfilRepository.findAll());
    }

    @PostMapping
    public ResponseEntity<Perfil> crear(@Valid @RequestBody Perfil perfil) {
        String nombreFormateado = perfil.getNombre().trim().toUpperCase();
        if (!nombreFormateado.startsWith("ROLE_")) {
            nombreFormateado = "ROLE_" + nombreFormateado;
        }
        if (perfilRepository.findByNombre(nombreFormateado).isPresent()) {
            throw new RuntimeException("El perfil " + nombreFormateado + " ya existe");
        }
        perfil.setNombre(nombreFormateado);
        return ResponseEntity.status(HttpStatus.CREATED).body(perfilRepository.save(perfil));
    }
}
