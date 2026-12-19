package com.neurofit.api.dto;

/** Respuesta del login: token JWT y datos básicos de la sesión. */
public record AuthResponse(
        String token,
        String tipo,
        long expiraEnSegundos,
        String correo,
        String rol
) {}
