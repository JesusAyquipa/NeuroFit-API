package com.neurofit.api.security;

import com.neurofit.api.model.Rol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.util.Date;

/**
 * Genera y valida tokens JWT firmados con HMAC-SHA.
 * La clave se lee de la propiedad {@code jwt.secret} (variable de entorno JWT_SECRET),
 * codificada en Base64 y de al menos 256 bits. Nunca se guarda en el código.
 */
@Component
public class JwtUtil {

    static final String CLAIM_ROL = "rol";
    private static final int MIN_KEY_BYTES = 32;

    private final SecretKey key;
    private final Duration expiracion;

    public JwtUtil(@Value("${jwt.secret}") String secretBase64,
                   @Value("${jwt.expiration-minutes:480}") long expiracionMinutos) {
        byte[] bytes;
        try {
            bytes = Decoders.BASE64.decode(secretBase64.trim());
        } catch (RuntimeException e) {
            throw new IllegalStateException("JWT_SECRET debe estar codificada en Base64", e);
        }
        if (bytes.length < MIN_KEY_BYTES) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 256 bits (32 bytes) antes de codificar en Base64");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expiracion = Duration.ofMinutes(expiracionMinutos);
    }

    public String generateToken(String correo, Rol rol) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(correo)
                .claim(CLAIM_ROL, rol.name())
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + expiracion.toMillis()))
                .signWith(key)
                .compact();
    }

    /** Valida firma y expiración. Lanza {@link JwtException} si el token no es válido. */
    public Claims validar(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpiracionSegundos() {
        return expiracion.toSeconds();
    }
}
