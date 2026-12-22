package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean 
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable()) // Deshabilitado para facilitar llamadas fetch REST
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin())) // Permite abrir /h2-console
            .authorizeHttpRequests(auth -> auth
                // Recursos estáticos y consola H2
                .requestMatchers("/login.html","/webjars/**", "/styles.css", "/app.js", "/h2-console/**").permitAll()
                
                // Permisos de CAJERO y ADMIN
                .requestMatchers(HttpMethod.GET, "/api/productos/barcode/**").hasAnyRole("CAJERO", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/ventas").hasAnyRole("CAJERO", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/usuarios/me").authenticated()
                
                // Permisos exclusivos de ADMIN
                .requestMatchers("/api/productos/**").hasRole("ADMIN")
                .requestMatchers("/api/ventas/corte-dia", "/api/ventas/hoy").hasAnyRole("CAJERO","ADMIN")
                .requestMatchers("/api/usuarios/**").hasRole("ADMIN")
                .requestMatchers("/api/perfiles/**").hasRole("ADMIN")

                
                // Cualquier otra vista requiere estar autenticado
                .anyRequest().authenticated()
            )
            .formLogin(form -> form 
            		.loginPage("/login.html")
            		.loginProcessingUrl("/login")
            		.defaultSuccessUrl("/index.html",true)
            		.failureUrl("/login.html?error=true")
            		.permitAll()
            )
            .logout(logout -> logout
            		.logoutUrl("/logout")
            		.logoutSuccessUrl("/login.html?logout=true")
            		.permitAll()
            );
            		//Customizer.withDefaults()) // Pantalla de login automática de Spring
            //.logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll());
        

        return http.build();
    }
}
