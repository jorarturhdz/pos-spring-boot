package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable()) // Deshabilitado para facilitar llamadas fetch REST
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin())) // Permite abrir /h2-console
            .authorizeHttpRequests(auth -> auth
                // Recursos estáticos y consola H2
                .requestMatchers("/webjars/**", "/styles.css", "/app.js", "/h2-console/**").permitAll()
                
                // Permisos de CAJERO y ADMIN (Escanear productos y cobrar)
                .requestMatchers(HttpMethod.GET, "/api/productos/barcode/**").hasAnyRole("CAJERO", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/ventas").hasAnyRole("CAJERO", "ADMIN")
                
                // Permisos exclusivos de ADMIN (Gestionar inventario y ver corte de caja)
                .requestMatchers("/api/productos/**").hasRole("ADMIN")
                .requestMatchers("/api/ventas/corte-dia", "/api/ventas/hoy").hasRole("ADMIN")
                
                // Agrega estas dos reglas dentro de authorizeHttpRequests en SecurityConfig.java:
                .requestMatchers(HttpMethod.GET, "/api/usuarios/me").authenticated()
                .requestMatchers("/api/usuarios/**").hasRole("ADMIN")

                
                // Cualquier otra vista requiere estar autenticado
                .anyRequest().authenticated()
            )
            .formLogin(Customizer.withDefaults()) // Pantalla de login automática de Spring
            .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll());

        return http.build();
    }
}
