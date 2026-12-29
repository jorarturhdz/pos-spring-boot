package com.example.demo.controller;

import com.example.demo.model.Producto;
import com.example.demo.service.BarcodeService;
import com.example.demo.service.ProductoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService productoService;
    private final BarcodeService barcodeService;

    @GetMapping
    public ResponseEntity<List<Producto>> listarTodos() {
        return ResponseEntity.ok(productoService.listarActivos());
    }

    // Endpoint que simula el escaneo con pistola de código de barras
    @GetMapping("/barcode/{codigo}")
    public ResponseEntity<Producto> escanearCodigo(@PathVariable String codigo) {
        return ResponseEntity.ok(productoService.buscarPorCodigoBarras(codigo));
    }

    // Endpoint para ver/imprimir la imagen PNG del código de barras en el navegador
    @GetMapping(value = "/barcode-image/{codigo}", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> obtenerImagenBarcode(@PathVariable String codigo) throws Exception {
        byte[] imagen = barcodeService.generarCodigoBarrasPng(codigo);
        return ResponseEntity.ok(imagen);
    }

    // Alerta de inventario bajo
    @GetMapping("/bajo-stock")
    public ResponseEntity<List<Producto>> obtenerBajoStock() {
        return ResponseEntity.ok(productoService.listarBajoStock());
    }

    @PostMapping
    public ResponseEntity<Producto> crear(@Valid @RequestBody Producto producto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productoService.crear(producto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Producto> actualizar(@PathVariable Long id, @Valid @RequestBody Producto producto) {
        return ResponseEntity.ok(productoService.actualizar(id, producto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        productoService.eliminarLogico(id);
        return ResponseEntity.noContent().build();
    }
    
    @GetMapping("/inactivos")
    public ResponseEntity<List<Producto>> listarInactivos() {
        return ResponseEntity.ok(productoService.listarInactivos());
    }

    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<Void> reactivar(@PathVariable Long id) {
        productoService.reactivar(id);
        return ResponseEntity.noContent().build();
    }
    
    @GetMapping("/buscar")
    public ResponseEntity<List<Producto>> buscarPorNombre(@RequestParam String q) {
        return ResponseEntity.ok(productoService.buscarPorNombre(q));
    }


}
