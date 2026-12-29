package com.example.demo.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DevolucionParcialRequest(
    @NotNull(message = "El ID del detalle es obligatorio")
    Long detalleId,

    @NotNull(message = "La cantidad a devolver es obligatoria")
    @Min(value = 1, message = "Debe devolver al menos 1 unidad")
    Integer cantidadDevolver,

    @NotBlank(message = "El motivo de la devolución es obligatorio")
    String motivo
) {}
