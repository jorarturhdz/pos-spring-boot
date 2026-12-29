package com.example.demo.service;

import com.example.demo.model.Producto;
import com.example.demo.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final KardexService kardexService;

    @Transactional(readOnly = true)
    public List<Producto> listarActivos() {
        return productoRepository.findByActivoTrue();
    }

    @Transactional(readOnly = true)
    public Producto buscarPorCodigoBarras(String codigoBarras) {
        return productoRepository.findByCodigoBarrasAndActivoTrue(codigoBarras)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado con código: " + codigoBarras));
    }

    @Transactional(readOnly = true)
    public List<Producto> listarBajoStock() {
        return productoRepository.findProductosConBajoStock();
    }

    @Transactional
    public Producto crear(Producto producto) {
        if (productoRepository.findByCodigoBarrasAndActivoTrue(producto.getCodigoBarras()).isPresent()) {
            throw new RuntimeException("Ya existe un producto activo con el código: " + producto.getCodigoBarras());
        }
        producto.setActivo(true);
        
        Producto guardado = productoRepository.save(producto);
        if (guardado.getStockActual() > 0) {
            kardexService.registrarMovimiento(guardado, "ENTRADA_INICIAL", 
            		guardado.getStockActual(), 0, guardado.getStockActual(), "Alta inicial de producto");
        }
        return guardado;        
    }

    @Transactional
    public Producto actualizar(Long id, Producto datosActualizados) {
        Producto existente = productoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado con ID: " + id));
        
        int stockAntes = existente.getStockActual();
        int stockDespues = datosActualizados.getStockActual();

        existente.setCodigoBarras(datosActualizados.getCodigoBarras());
        existente.setNombre(datosActualizados.getNombre());
        existente.setDescripcion(datosActualizados.getDescripcion());
        existente.setPrecioCompra(datosActualizados.getPrecioCompra());
        existente.setPrecioVenta(datosActualizados.getPrecioVenta());
        existente.setStockActual(datosActualizados.getStockActual());
        existente.setStockMinimo(datosActualizados.getStockMinimo());
        
        Producto actualizado = productoRepository.save(existente);
        if (stockAntes != stockDespues) {
            kardexService.registrarMovimiento(actualizado, "AJUSTE_EDICION", 
            		stockDespues - stockAntes, stockAntes, stockDespues, "Edición directa de catálogo");
        }
        return actualizado;
    }
    
    @Transactional
    public Producto ajustarStock(Long id, String tipo, int cantidad, String motivo) {
        if (cantidad <= 0) throw new RuntimeException("La cantidad debe ser mayor a 0");
        if (motivo == null || motivo.trim().length() < 4) throw new RuntimeException("Ingresa un motivo o folio válido");

        Producto producto = productoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado"));

        int stockAntes = producto.getStockActual();
        int delta = "ENTRADA_COMPRA".equalsIgnoreCase(tipo) ? cantidad : -cantidad;
        int stockNuevo = stockAntes + delta;

        if (stockNuevo < 0) {
            throw new RuntimeException("No puedes descontar " + cantidad + " unidades; stock actual: " + stockAntes);
        }

        producto.setStockActual(stockNuevo);
        Producto guardado = productoRepository.save(producto);

        kardexService.registrarMovimiento(guardado, tipo.toUpperCase(), delta, stockAntes, stockNuevo, motivo.trim());
        return guardado;
    }


    @Transactional(readOnly = true)
    public List<Producto> listarInactivos() {
        return productoRepository.findByActivoFalse();
    }

    @Transactional
    public void eliminarLogico(Long id) {
        Producto existente = productoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado con ID: " + id));

        if (existente.getStockActual() > 0) {
            throw new RuntimeException("No se puede eliminar '" + existente.getNombre() + 
                    "' porque aún tiene " + existente.getStockActual() + " unidades en stock.");
        }

        existente.setActivo(false);
        productoRepository.save(existente);
    }

    @Transactional
    public void reactivar(Long id) {
        Producto existente = productoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado con ID: " + id));
        existente.setActivo(true);
        productoRepository.save(existente);
    }
    
    @Transactional(readOnly = true)
    public List<Producto> buscarPorNombre(String termino) {
        if (termino == null || termino.trim().isEmpty()) {
            return List.of();
        }
        return productoRepository.findTop10ByNombreContainingIgnoreCaseAndActivoTrue(termino.trim());
    }


}
