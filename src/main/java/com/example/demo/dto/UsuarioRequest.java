package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;

public record UsuarioRequest(
    @NotBlank(message = "El nombre de usuario es obligatorio")
    String username,

    @NotBlank(message = "La contraseña es obligatorio")
    String password,

    @NotBlank(message = "El nombre completo es obligatorio")
    String nombreCompleto,

    @NotBlank(message = "El rol es obligatorio")
    String rol
) {}
