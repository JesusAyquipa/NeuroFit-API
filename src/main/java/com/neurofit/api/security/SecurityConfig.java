package com.neurofit.api.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtUtil jwtUtil) {
        this.jwtAuthFilter = new JwtAuthFilter(jwtUtil);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // Deshabilita CSRF ya que usaremos tokens
            .csrf(AbstractHttpConfigurer::disable)
            // Configuración de CORS
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            // Gestión de sesiones Stateless
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // Reglas de autorización
            .authorizeHttpRequests(auth -> auth
                // Rutas públicas de Swagger y errores
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/docs", "/swagger-ui.html", "/error").permitAll()
                // Permitir Login y POST a pacientes públicamente
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/pacientes").permitAll()
                // Permitir GET a servicios públicamente
                .requestMatchers(HttpMethod.GET, "/api/servicios").permitAll()
                // Cualquier otra petición (ej: GET) debe estar autenticada
                .anyRequest().authenticated()
            )
            // Añadir el filtro JWT ANTES del filtro de autenticación estándar de Spring
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
            
        return http.build();
    }

    /**
     * Única configuración CORS de la API. Spring Security la aplica antes que
     * cualquier otro filtro, así que las peticiones preflight (OPTIONS) del
     * frontend no son bloqueadas por la autenticación.
     * Permite NeuroFit-WEB (Live Server, :5500) y NeuroFit-Admin (Vite, :5173)
     * en cualquier puerto de localhost / 127.0.0.1.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("http://localhost:*", "http://127.0.0.1:*"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}
