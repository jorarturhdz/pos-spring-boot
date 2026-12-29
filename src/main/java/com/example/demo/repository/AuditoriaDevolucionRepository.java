package com.example.demo.repository;

import com.example.demo.model.AuditoriaDevolucion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface AuditoriaDevolucionRepository extends JpaRepository<AuditoriaDevolucion, Long> {
    List<AuditoriaDevolucion> findByFechaHoraBetweenOrderByFechaHoraDesc(LocalDateTime inicio, LocalDateTime fin);
}
