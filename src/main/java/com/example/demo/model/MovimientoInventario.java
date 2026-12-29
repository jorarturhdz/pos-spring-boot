package com.example.demo.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "movimientos_inventario")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MovimientoInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Column(nullable = false)
    private String tipoMovimiento; // "ENTRADA_COMPRA", "SALIDA_VENTA", "DEVOLUCION", "MERMA", "AJUSTE"

    @Column(nullable = false)
    private Integer cantidad; // Positivo (+20) o Negativo (-2)

    @Column(nullable = false)
    private Integer stockAnterior;

    @Column(nullable = false)
    private Integer stockNuevo;

    @Column(nullable = false)
    private String referencia; // Ej. "Venta VTA-123", "Merma por caducidad", "Factura #45"

    @Column(nullable = false)
    private String usuarioRegistro;

    @Column(nullable = false)
    private LocalDateTime fechaHora;

    @PrePersist
    public void prePersist() {
        this.fechaHora = LocalDateTime.now();
    }
}
