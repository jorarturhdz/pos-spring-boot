package com.example.demo.dto;

public record UsuarioResponse(
    Long id,
    String username,
    String nombreCompleto,
    String rol,
    Boolean activo
) {}
