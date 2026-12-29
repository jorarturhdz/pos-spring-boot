package com.example.demo.controller;

import com.example.demo.dto.CorteCajaResponse;
import com.example.demo.dto.DevolucionParcialRequest;
import com.example.demo.dto.VentaRequest;
import com.example.demo.model.AuditoriaDevolucion;
import com.example.demo.model.MovimientoCaja;
import com.example.demo.model.Venta;
import com.example.demo.service.VentaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ventas")
@RequiredArgsConstructor
public class VentaController {

	private final VentaService ventaService;

	@GetMapping
	public ResponseEntity<List<Venta>> listarVentas() {
		return ResponseEntity.ok(ventaService.listarTodas());
	}

	@PostMapping
	public ResponseEntity<Venta> procesarVenta(@Valid @RequestBody VentaRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ventaService.registrarVenta(request));
	}

	@GetMapping("/hoy")
	public ResponseEntity<List<Venta>> listarVentasDeHoy(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
		return ResponseEntity.ok(ventaService.listarVentasDeHoy(inicio, fin));
	}

	@GetMapping("/corte-dia")
	public ResponseEntity<CorteCajaResponse> obtenerCorteDelDia(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
		return ResponseEntity.ok(ventaService.generarCorteDelDia(inicio, fin));
	}

	@PatchMapping("/{id}/cancelar")
	public ResponseEntity<Venta> cancelarVenta(@PathVariable Long id, @RequestBody Map<String, String> body) {
		return ResponseEntity.ok(ventaService.cancelarVenta(id, body.get("motivo")));
	}

	@GetMapping("/auditoria")
	public ResponseEntity<List<AuditoriaDevolucion>> obtenerAuditoria(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
		return ResponseEntity.ok(ventaService.listarAuditoriaPorRango(inicio, fin));
	}

	@PostMapping("/{id}/devolucion-parcial")
	public ResponseEntity<Venta> devolverParcial(@PathVariable Long id,
			@Valid @RequestBody DevolucionParcialRequest request) {
		return ResponseEntity.ok(ventaService.devolverArticuloParcial(id, request));
	}

	@PostMapping("/movimientos-caja")
	public ResponseEntity<MovimientoCaja> registrarMovimiento(@Valid @RequestBody MovimientoCaja movimiento) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ventaService.registrarMovimientoCaja(movimiento));
	}

	@GetMapping("/movimientos-caja")
	public ResponseEntity<List<MovimientoCaja>> listarMovimientos(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
		return ResponseEntity.ok(ventaService.listarMovimientosPorRango(inicio, fin));
	}

}
