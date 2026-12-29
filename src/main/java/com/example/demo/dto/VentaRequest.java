package com.example.demo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record VentaRequest(
    @NotBlank(message = "El método de pago es obligatorio")
    String metodoPago,

    String referenciaPago,

    @NotEmpty(message = "La venta debe tener al menos un producto")
    @Valid
    List<ItemVentaRequest> items
) {}
