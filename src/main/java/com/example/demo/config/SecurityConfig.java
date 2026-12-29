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
		http.csrf(csrf -> csrf.disable()).headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/login.html", "/webjars/**", "/styles.css", "/app.js", "/h2-console/**").permitAll()
						
						.requestMatchers("/api/usuarios/recuperar/**").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/usuarios/me").authenticated()
						
						// Permisos granulares por módulo
						.requestMatchers(HttpMethod.GET, "/api/productos/barcode/**").hasAuthority("PERM_CAJA")
						.requestMatchers(HttpMethod.GET, "/api/productos/buscar").hasAuthority("PERM_CAJA")
						.requestMatchers(HttpMethod.POST, "/api/ventas").hasAuthority("PERM_CAJA")
						.requestMatchers("/api/productos/**").hasAuthority("PERM_INVENTARIO")
						.requestMatchers("/api/ventas/corte-dia", "/api/ventas/hoy").hasAuthority("PERM_CORTE")
						.requestMatchers("/api/usuarios/**", "/api/perfiles/**").hasAuthority("PERM_USUARIOS")
					    .requestMatchers(HttpMethod.PATCH, "/api/ventas/*/cancelar").hasAuthority("PERM_CANCELAR")
					    .requestMatchers(HttpMethod.POST, "/api/ventas/*/devolucion-parcial").hasAuthority("PERM_CANCELAR")
					    .requestMatchers(HttpMethod.GET, "/api/ventas/auditoria").hasAuthority("PERM_GANANCIA")
					    .requestMatchers("/api/ventas/movimientos-caja").hasAuthority("PERM_CORTE")
					    
						.anyRequest().authenticated())
				.formLogin(form -> form.loginPage("/login.html").loginProcessingUrl("/login")
						.defaultSuccessUrl("/index.html", true).failureUrl("/login.html?error=true").permitAll())
				.logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login.html?logout=true").permitAll());

		return http.build();
	}

}
