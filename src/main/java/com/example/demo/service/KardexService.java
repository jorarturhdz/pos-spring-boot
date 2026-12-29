package com.example.demo.service;

import com.example.demo.model.MovimientoInventario;
import com.example.demo.model.Producto;
import com.example.demo.repository.MovimientoInventarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class KardexService {

    private final MovimientoInventarioRepository movimientoRepository;

    @Transactional
    public void registrarMovimiento(Producto producto, String tipo, int cantidadDelta, int stockAnterior, int stockNuevo, String referencia) {
        if (cantidadDelta == 0) return;

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String usuario = (auth != null) ? auth.getName() : "SISTEMA";

        MovimientoInventario mov = MovimientoInventario.builder()
                .producto(producto)
                .tipoMovimiento(tipo)
                .cantidad(cantidadDelta)
                .stockAnterior(stockAnterior)
                .stockNuevo(stockNuevo)
                .referencia(referencia)
                .usuarioRegistro(usuario)
                .build();

        movimientoRepository.save(mov);
    }

    @Transactional(readOnly = true)
    public List<MovimientoInventario> listarUltimosMovimientos() {
        return movimientoRepository.findTop100ByOrderByFechaHoraDesc();
    }

    @Transactional(readOnly = true)
    public List<MovimientoInventario> listarPorProducto(Long productoId) {
        return movimientoRepository.findByProductoIdOrderByFechaHoraDesc(productoId);
    }
}
