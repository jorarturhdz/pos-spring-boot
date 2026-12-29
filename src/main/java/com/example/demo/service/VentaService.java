package com.example.demo.service;

import com.example.demo.dto.CorteCajaResponse;
import com.example.demo.dto.DevolucionParcialRequest;
import com.example.demo.dto.ItemVentaRequest;
import com.example.demo.dto.VentaRequest;
import com.example.demo.model.AuditoriaDevolucion;
import com.example.demo.model.DetalleVenta;
import com.example.demo.model.MovimientoCaja;
import com.example.demo.model.Producto;
import com.example.demo.model.Venta;
import com.example.demo.repository.AuditoriaDevolucionRepository;
import com.example.demo.repository.MovimientoCajaRepository;
import com.example.demo.repository.ProductoRepository;
import com.example.demo.repository.VentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VentaService {

	private final VentaRepository ventaRepository;
	private final ProductoRepository productoRepository;
	private final AuditoriaDevolucionRepository auditoriaRepository;
	private final MovimientoCajaRepository movimientoCajaRepository;
	private final KardexService kardexService;

	@Transactional(readOnly = true)
	public List<Venta> listarTodas() {
		return ventaRepository.findAll();
	}

	@Transactional
	public Venta registrarVenta(VentaRequest request) {
		
		String metodo = request.metodoPago().toUpperCase();
        String referencia = (request.referenciaPago() != null) ? request.referenciaPago().trim() : null;

        if (("TARJETA".equals(metodo) || "TRANSFERENCIA".equals(metodo))
                && (referencia == null || referencia.isEmpty())) {
            throw new RuntimeException("Debes ingresar el folio de autorización o referencia para pagos con " + metodo);
        }
		
		Venta venta = new Venta();
		venta.setFolio("VTA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
		venta.setMetodoPago(request.metodoPago().toUpperCase());
		venta.setReferenciaPago("EFECTIVO".equals(metodo) ? null : referencia);
        venta.setEstado("COMPLETADA");

		BigDecimal totalVenta = BigDecimal.ZERO;

		for (ItemVentaRequest itemReq : request.items()) {
			Producto producto = productoRepository.findByCodigoBarrasAndActivoTrue(itemReq.codigoBarras())
					.orElseThrow(() -> new RuntimeException("Producto no encontrado: " + itemReq.codigoBarras()));

			if (producto.getStockActual() < itemReq.cantidad()) {
				throw new RuntimeException("Stock insuficiente para '" + producto.getNombre() + "'. Disponible: "
						+ producto.getStockActual() + ", Solicitado: " + itemReq.cantidad());
			}

			// Descontar inventario
			producto.setStockActual(producto.getStockActual() - itemReq.cantidad());
			productoRepository.save(producto);
			
			int stockAntes = producto.getStockActual() + itemReq.cantidad();
			kardexService.registrarMovimiento(producto, "SALIDA_VENTA", -itemReq.cantidad(), stockAntes, producto.getStockActual(), "Venta " + venta.getFolio());


			// Calcular subtotal del renglón
			BigDecimal subtotal = producto.getPrecioVenta().multiply(BigDecimal.valueOf(itemReq.cantidad()));
			totalVenta = totalVenta.add(subtotal);

			DetalleVenta detalle = DetalleVenta.builder().venta(venta).producto(producto).cantidad(itemReq.cantidad())
					.precioUnitario(producto.getPrecioVenta()).subtotal(subtotal).build();

			venta.getDetalles().add(detalle);
		}

		venta.setTotal(totalVenta);
		return ventaRepository.save(venta);
	}

	@Transactional(readOnly = true)
	public List<Venta> listarVentasDeHoy(LocalDateTime inicio, LocalDateTime fin) {
		LocalDateTime fechaInicio = (inicio != null) ? inicio : LocalDate.now().atStartOfDay();
		LocalDateTime fechaFin = (fin != null) ? fin : LocalDate.now().atTime(LocalTime.MAX);
		return ventaRepository.findByFechaHoraBetweenOrderByFechaHoraDesc(fechaInicio, fechaFin);
	}

	@Transactional(readOnly = true)
	public CorteCajaResponse generarCorteDelDia(LocalDateTime inicio, LocalDateTime fin) {

		List<Venta> ventasHoy = listarVentasDeHoy(inicio, fin);

		int ticketsActivos = 0;

		BigDecimal ingresoTotal = BigDecimal.ZERO;
		BigDecimal efectivo = BigDecimal.ZERO;
		BigDecimal tarjeta = BigDecimal.ZERO;
		BigDecimal transferencia = BigDecimal.ZERO;
		BigDecimal gananciaNeta = BigDecimal.ZERO;

		for (Venta v : ventasHoy) {

			if ("CANCELADA".equals(v.getEstado())) {
				continue;
			}

			ticketsActivos++;

			ingresoTotal = ingresoTotal.add(v.getTotal());
			switch (v.getMetodoPago()) {
			case "EFECTIVO" -> efectivo = efectivo.add(v.getTotal());
			case "TARJETA" -> tarjeta = tarjeta.add(v.getTotal());
			case "TRANSFERENCIA" -> transferencia = transferencia.add(v.getTotal());
			}

			for (DetalleVenta dt : v.getDetalles()) {
				BigDecimal utilidadUnitaria = dt.getPrecioUnitario().subtract(dt.getProducto().getPrecioCompra());
				gananciaNeta = gananciaNeta.add(utilidadUnitaria.multiply(BigDecimal.valueOf(dt.getCantidad())));
			}
		}
		
        List<MovimientoCaja> movimientos = listarMovimientosPorRango(inicio, fin);
        BigDecimal entradasEfectivo = BigDecimal.ZERO;
        BigDecimal retirosEfectivo = BigDecimal.ZERO;

        for (MovimientoCaja m : movimientos) {
            if ("RETIRO".equals(m.getTipo())) {
                retirosEfectivo = retirosEfectivo.add(m.getMonto());
            } else {
                // FONDO_INICIAL o ENTRADA suman a la caja
                entradasEfectivo = entradasEfectivo.add(m.getMonto());
            }
        }

        BigDecimal efectivoEnCaja = efectivo.add(entradasEfectivo).subtract(retirosEfectivo);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean puedeVerGanancia = auth != null
                && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("PERM_GANANCIA"));

        return new CorteCajaResponse(
                ticketsActivos,
                ingresoTotal,
                efectivo,
                tarjeta,
                transferencia,
                entradasEfectivo,
                retirosEfectivo,
                efectivoEnCaja,
                puedeVerGanancia ? gananciaNeta : BigDecimal.ZERO
        );

		
	}

	@Transactional
	public Venta devolverArticuloParcial(Long ventaId, DevolucionParcialRequest request) {
		Venta venta = ventaRepository.findById(ventaId).orElseThrow(() -> new RuntimeException("Venta no encontrada"));

		if ("CANCELADA".equals(venta.getEstado())) {
			throw new RuntimeException("No se pueden devolver artículos de un ticket cancelado");
		}

		DetalleVenta detalle = venta.getDetalles().stream().filter(d -> d.getId().equals(request.detalleId()))
				.findFirst().orElseThrow(() -> new RuntimeException("El artículo no pertenece a este ticket"));

		if (request.cantidadDevolver() > detalle.getCantidad()) {
			throw new RuntimeException(
					"No puedes devolver más unidades de las compradas (" + detalle.getCantidad() + ")");
		}

		// 1. Reintegrar unidades al stock del producto
		Producto producto = detalle.getProducto();
		producto.setStockActual(producto.getStockActual() + request.cantidadDevolver());
		productoRepository.save(producto);
		
		int stockAntes = producto.getStockActual() - request.cantidadDevolver();
		kardexService.registrarMovimiento(producto, "DEVOLUCION", 
				request.cantidadDevolver(), stockAntes, producto.getStockActual(), "Devolución parcial " + venta.getFolio());


		// 2. Actualizar o eliminar el renglón de la venta
		int cantidadRestante = detalle.getCantidad() - request.cantidadDevolver();
		if (cantidadRestante == 0) {
			venta.getDetalles().remove(detalle);
		} else {
			detalle.setCantidad(cantidadRestante);
			detalle.setSubtotal(detalle.getPrecioUnitario().multiply(BigDecimal.valueOf(cantidadRestante)));
		}

		// 3. Recalcular el total del ticket (o cancelarlo si quedó vacío)
		if (venta.getDetalles().isEmpty()) {
			venta.setTotal(BigDecimal.ZERO);
			venta.setEstado("CANCELADA");
		} else {
			BigDecimal nuevoTotal = venta.getDetalles().stream().map(DetalleVenta::getSubtotal).reduce(BigDecimal.ZERO,
					BigDecimal::add);
			venta.setTotal(nuevoTotal);
		}

		BigDecimal montoDevuelto = detalle.getPrecioUnitario().multiply(BigDecimal.valueOf(request.cantidadDevolver()));
		String usuarioActual = SecurityContextHolder.getContext().getAuthentication().getName();

		auditoriaRepository.save(AuditoriaDevolucion.builder().folioVenta(venta.getFolio())
				.tipoMovimiento("DEVOLUCION_PARCIAL")
				.detalleAfectado(request.cantidadDevolver() + "x " + producto.getNombre()).montoDevuelto(montoDevuelto)
				.motivo(request.motivo().trim()).usuarioEjecuto(usuarioActual).build());

		return ventaRepository.save(venta);
	}

	@Transactional
	public Venta cancelarVenta(Long id, String motivo) {
		if (motivo == null || motivo.trim().length() < 5) {
			throw new RuntimeException("Debes escribir un motivo válido (mínimo 5 caracteres) para cancelar el ticket");
		}

		Venta venta = ventaRepository.findById(id)
				.orElseThrow(() -> new RuntimeException("Venta no encontrada con ID: " + id));

		if ("CANCELADA".equals(venta.getEstado())) {
			throw new RuntimeException("El ticket " + venta.getFolio() + " ya fue cancelado previamente");
		}

		for (DetalleVenta detalle : venta.getDetalles()) {
			Producto producto = detalle.getProducto();
			producto.setStockActual(producto.getStockActual() + detalle.getCantidad());
			productoRepository.save(producto);
			int stockAntes = producto.getStockActual() - detalle.getCantidad();
			kardexService.registrarMovimiento(producto, "DEVOLUCION", 
					detalle.getCantidad(), stockAntes, producto.getStockActual(), "Cancelación " + venta.getFolio() + " (" + motivo.trim() + ")");

		}

		venta.setEstado("CANCELADA");
		Venta guardada = ventaRepository.save(venta);

		// Registrar en bitácora de auditoría
		String usuarioActual = SecurityContextHolder.getContext().getAuthentication().getName();
		auditoriaRepository
				.save(AuditoriaDevolucion.builder().folioVenta(venta.getFolio()).tipoMovimiento("CANCELACION_TOTAL")
						.detalleAfectado("Ticket completo (" + venta.getDetalles().size() + " conceptos)")
						.montoDevuelto(venta.getTotal()).motivo(motivo.trim()).usuarioEjecuto(usuarioActual).build());

		return guardada;
	}

	@Transactional(readOnly = true)
	public List<AuditoriaDevolucion> listarAuditoriaPorRango(LocalDateTime inicio, LocalDateTime fin) {
		LocalDateTime fechaInicio = (inicio != null) ? inicio : LocalDate.now().atStartOfDay();
		LocalDateTime fechaFin = (fin != null) ? fin : LocalDate.now().atTime(LocalTime.MAX);
		return auditoriaRepository.findByFechaHoraBetweenOrderByFechaHoraDesc(fechaInicio, fechaFin);
	}
	
	// Agrega este método para registrar un movimiento de caja en VentaService.java:
	@Transactional
	public MovimientoCaja registrarMovimientoCaja(MovimientoCaja mov) {
	    String usuarioActual = SecurityContextHolder.getContext().getAuthentication().getName();
	    mov.setTipo(mov.getTipo().toUpperCase());
	    mov.setUsuarioRegistro(usuarioActual);
	    return movimientoCajaRepository.save(mov);
	}

	@Transactional(readOnly = true)
	public List<MovimientoCaja> listarMovimientosPorRango(LocalDateTime inicio, LocalDateTime fin) {
	    LocalDateTime fechaInicio = (inicio != null) ? inicio : LocalDate.now().atStartOfDay();
	    LocalDateTime fechaFin = (fin != null) ? fin : LocalDate.now().atTime(LocalTime.MAX);
	    return movimientoCajaRepository.findByFechaHoraBetweenOrderByFechaHoraDesc(fechaInicio, fechaFin);
	}


}
