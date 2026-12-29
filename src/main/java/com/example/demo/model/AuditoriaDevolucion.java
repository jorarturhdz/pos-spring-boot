package com.example.demo.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "auditoria_devoluciones")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditoriaDevolucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String folioVenta;

    @Column(nullable = false)
    private String tipoMovimiento; // "CANCELACION_TOTAL" o "DEVOLUCION_PARCIAL"

    @Column(nullable = false)
    private String detalleAfectado;

    @Column(nullable = false)
    private BigDecimal montoDevuelto;

    @Column(nullable = false)
    private String motivo;

    @Column(nullable = false)
    private String usuarioEjecuto;

    @Column(nullable = false)
    private LocalDateTime fechaHora;

    @PrePersist
    public void prePersist() {
        this.fechaHora = LocalDateTime.now();
    }
}
