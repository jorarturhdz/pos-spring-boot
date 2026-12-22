package com.example.demo.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "perfiles")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Perfil {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre del perfil es obligatorio")
    @Column(unique = true, nullable = false)
    private String nombre; // Ej. ROLE_ADMIN, ROLE_CAJERO, ROLE_SUPERVISOR

    private String descripcion;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "perfil_permisos", joinColumns = @JoinColumn(name = "perfil_id"))
    @Column(name = "permiso")
    @Builder.Default
    private List<String> permisos = new ArrayList<>();
}
