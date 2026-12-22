package com.example.demo.service;

import com.example.demo.dto.CorteCajaResponse;
import com.example.demo.dto.ItemVentaRequest;
import com.example.demo.dto.VentaRequest;
import com.example.demo.model.DetalleVenta;
import com.example.demo.model.Producto;
import com.example.demo.model.Venta;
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

	@Transactional(readOnly = true)
	public List<Venta> listarTodas() {
		return ventaRepository.findAll();
	}

	@Transactional
	public Venta registrarVenta(VentaRequest request) {
		Venta venta = new Venta();
		venta.setFolio("VTA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
		venta.setMetodoPago(request.metodoPago().toUpperCase());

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
		LocalDateTime fechaInicio = (inicio != null) ? inicio :  LocalDate.now().atStartOfDay();
		LocalDateTime fechaFin = (fin != null) ? fin : LocalDate.now().atTime(LocalTime.MAX);
		return ventaRepository.findByFechaHoraBetweenOrderByFechaHoraDesc(fechaInicio, fechaFin);
	}

	@Transactional(readOnly = true)
	public CorteCajaResponse generarCorteDelDia(LocalDateTime inicio, LocalDateTime fin) {
		
				
		List<Venta> ventasHoy = listarVentasDeHoy(inicio, fin);
		
		BigDecimal ingresoTotal = BigDecimal.ZERO;
	    BigDecimal efectivo = BigDecimal.ZERO;
	    BigDecimal tarjeta = BigDecimal.ZERO;
	    BigDecimal transferencia = BigDecimal.ZERO;
	    BigDecimal gananciaNeta = BigDecimal.ZERO;
	    
	    for(Venta v : ventasHoy) {
	    	ingresoTotal = ingresoTotal.add(v.getTotal());
	    	switch (v.getMetodoPago()) {
			case "EFECTIVO" -> efectivo = efectivo.add(v.getTotal());
			case "TARJETA" -> tarjeta = tarjeta.add(v.getTotal());
			case "TRANSFERENCIA" -> transferencia = transferencia.add(v.getTotal());
	    	}
	    
	    	
	    	for(DetalleVenta dt: v.getDetalles()) {
	    		BigDecimal utilidadUnitaria = dt.getPrecioUnitario().subtract(dt.getProducto().getPrecioCompra());
	    		gananciaNeta = gananciaNeta.add(utilidadUnitaria.multiply(BigDecimal.valueOf(dt.getCantidad())));
	    	}
	    }
	    
	    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
	    boolean puedeVerGanancia = auth != null && auth.getAuthorities().stream()
	            .anyMatch(a -> a.getAuthority().equals("PERM_GANANCIA"));

	    return new CorteCajaResponse(
	    	ventasHoy.size(),
	        ingresoTotal,
	        efectivo,
	        tarjeta,
	        transferencia,
	        puedeVerGanancia ? gananciaNeta : BigDecimal.ZERO
	    );

		
	}

}
