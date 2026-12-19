package com.neurofit.api.controller;

import com.neurofit.api.dto.AuthResponse;
import com.neurofit.api.dto.LoginRequest;
import com.neurofit.api.security.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
@Tag(name = "Autenticación", description = "Operaciones de login y generación de tokens JWT")
public class AuthController {

    private final JwtUtil jwtUtil;

    public AuthController(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Valida las credenciales y devuelve un token JWT")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        // Validación en memoria
        if ("admin@neurofit.pe".equals(request.correo()) && "admin123".equals(request.password())) {
            String token = jwtUtil.generateToken(request.correo());
            return ResponseEntity.ok(new AuthResponse(token));
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credenciales incorrectas");
    }
}
