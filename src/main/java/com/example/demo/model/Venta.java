package com.example.demo.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ventas")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Venta {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(unique = true, nullable = false)
	private String folio;

	@Column(name = "fecha_hora", nullable = false)
	private LocalDateTime fechaHora;

	@Column(nullable = false)
	private BigDecimal total;

	@Column(name = "metodo_pago", nullable = false)
	private String metodoPago; // EFECTIVO, TARJETA, TRANSFERENCIA
	
	@Builder.Default
	@Column(nullable = false)
	private String estado = "COMPLETADA"; // COMPLETADA o CANCELADA
	
    @Column(name = "referencia_pago")
    private String referenciaPago;


	@OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true)
	@Builder.Default
	private List<DetalleVenta> detalles = new ArrayList<>();

	@PrePersist
	public void prePersist() {
		this.fechaHora = LocalDateTime.now();
	}
}
