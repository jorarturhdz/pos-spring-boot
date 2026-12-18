package com.example.demo.service;

import com.example.demo.dto.ItemVentaRequest;
import com.example.demo.dto.VentaRequest;
import com.example.demo.model.DetalleVenta;
import com.example.demo.model.Producto;
import com.example.demo.model.Venta;
import com.example.demo.repository.ProductoRepository;
import com.example.demo.repository.VentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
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
                throw new RuntimeException("Stock insuficiente para '" + producto.getNombre() + 
                        "'. Disponible: " + producto.getStockActual() + ", Solicitado: " + itemReq.cantidad());
            }

            // Descontar inventario
            producto.setStockActual(producto.getStockActual() - itemReq.cantidad());
            productoRepository.save(producto);

            // Calcular subtotal del renglón
            BigDecimal subtotal = producto.getPrecioVenta().multiply(BigDecimal.valueOf(itemReq.cantidad()));
            totalVenta = totalVenta.add(subtotal);

            DetalleVenta detalle = DetalleVenta.builder()
                    .venta(venta)
                    .producto(producto)
                    .cantidad(itemReq.cantidad())
                    .precioUnitario(producto.getPrecioVenta())
                    .subtotal(subtotal)
                    .build();

            venta.getDetalles().add(detalle);
        }

        venta.setTotal(totalVenta);
        return ventaRepository.save(venta);
    }
}
