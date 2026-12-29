package com.example.demo.repository;

import com.example.demo.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    Optional<Producto> findByCodigoBarrasAndActivoTrue(String codigoBarras);

    List<Producto> findByActivoTrue();

    @Query("SELECT p FROM Producto p WHERE p.activo = true AND p.stockActual <= p.stockMinimo")
    List<Producto> findProductosConBajoStock();
    
 // Agrega este método en ProductoRepository.java:
    List<Producto> findByActivoFalse();
    
    List<Producto> findTop10ByNombreContainingIgnoreCaseAndActivoTrue(String nombre);


}
