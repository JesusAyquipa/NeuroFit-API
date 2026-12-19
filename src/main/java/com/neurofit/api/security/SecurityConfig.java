package com.neurofit.api.security;

import org.springframework.beans.factory.annotation.Qualifier;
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
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final HandlerExceptionResolver exceptionResolver;

    public SecurityConfig(JwtUtil jwtUtil,
                          @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        this.jwtAuthFilter = new JwtAuthFilter(jwtUtil);
        this.exceptionResolver = exceptionResolver;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // API stateless con tokens: no hay cookies de sesión que proteger con CSRF
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(auth -> auth
                // Documentación y errores
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/docs", "/swagger-ui.html", "/error").permitAll()
                // Rutas públicas que usa la web de pacientes
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/pacientes").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/servicios").permitAll()
                // Todo lo demás es gestión: solo administradores
                .anyRequest().hasRole("ADMIN")
            )
            // 401 / 403 con el mismo formato ApiError que el resto de errores (GlobalExceptionHandler)
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> exceptionResolver.resolveException(req, res, null, e))
                .accessDeniedHandler((req, res, e) -> exceptionResolver.resolveException(req, res, null, e))
            )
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
