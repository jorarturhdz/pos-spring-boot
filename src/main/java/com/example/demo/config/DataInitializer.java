package com.example.demo.config;

import com.example.demo.model.Perfil;
import com.example.demo.repository.PerfilRepository;
import lombok.RequiredArgsConstructor;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    
    private final PerfilRepository perfilRepository;

    @Override
    public void run(String... args) {    	
    	
    	Perfil adminPerfil = perfilRepository.findByNombre("ROLE_ADMIN")
    	        .orElse(Perfil.builder().nombre("ROLE_ADMIN").descripcion("Administrador - Acceso total").build());
        adminPerfil.setPermisos(List.of("PERM_CAJA", "PERM_INVENTARIO", "PERM_CORTE", "PERM_GANANCIA", "PERM_USUARIOS", "PERM_CANCELAR"));
    	perfilRepository.save(adminPerfil);

    	Perfil cajeroPerfil = perfilRepository.findByNombre("ROLE_CAJERO")
    	        .orElse(Perfil.builder().nombre("ROLE_CAJERO").descripcion("Cajero - Caja y Corte de turno").build());
    	cajeroPerfil.setPermisos(List.of("PERM_CAJA", "PERM_CORTE", "PERM_CANCELAR"));
    	perfilRepository.save(cajeroPerfil);

    }
}
