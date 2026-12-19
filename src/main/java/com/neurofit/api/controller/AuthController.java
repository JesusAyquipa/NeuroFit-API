package com.neurofit.api.controller;

import com.neurofit.api.dto.AuthResponse;
import com.neurofit.api.dto.LoginRequest;
import com.neurofit.api.model.Rol;
import com.neurofit.api.security.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación", description = "Login de administradores y emisión de tokens JWT")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    public AuthController(AuthenticationManager authenticationManager, JwtUtil jwtUtil) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    @SecurityRequirements // público: no requiere token
    @Operation(summary = "Iniciar sesión", description = "Valida correo y contraseña y devuelve un token JWT con el rol del usuario")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        // Lanza BadCredentialsException (→ 401) si el correo no existe o la contraseña no coincide
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.correo().trim(), request.password()));

        Rol rol = auth.getAuthorities().stream()
                .map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                .map(Rol::valueOf)
                .findFirst()
                .orElseThrow();
        String correo = auth.getName();
        return new AuthResponse(jwtUtil.generateToken(correo, rol), "Bearer",
                jwtUtil.getExpiracionSegundos(), correo, rol.name());
    }
}
