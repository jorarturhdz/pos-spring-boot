package com.example.demo.config;

import com.example.demo.model.Perfil;
//import com.example.demo.model.Usuario;
import com.example.demo.repository.PerfilRepository;
//import com.example.demo.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
//import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

//    private final UsuarioRepository usuarioRepository;
//    private final PasswordEncoder passwordEncoder;
    
    private final PerfilRepository perfilRepository;

    @Override
    public void run(String... args) {
    	
    	// Agrega private final PerfilRepository perfilRepository; en DataInitializer y dentro de run():
    	if (perfilRepository.count() == 0) {
    	    perfilRepository.save(Perfil.builder().nombre("ROLE_ADMIN").descripcion("Administrador - Acceso total").build());
    	    perfilRepository.save(Perfil.builder().nombre("ROLE_CAJERO").descripcion("Cajero - Caja y Corte de turno").build());
    	}

    	
        /*if (usuarioRepository.count() == 0) {
            usuarioRepository.save(Usuario.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("admin123"))
                    .nombreCompleto("Administrador General")
                    .rol("ROLE_ADMIN")
                    .build());

            usuarioRepository.save(Usuario.builder()
                    .username("cajero")
                    .password(passwordEncoder.encode("cajero123"))
                    .nombreCompleto("Cajero Turno Matutino")
                    .rol("ROLE_CAJERO")
                    .build());
        }*/
    }
}
