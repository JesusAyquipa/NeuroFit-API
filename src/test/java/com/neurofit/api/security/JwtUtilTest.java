package com.neurofit.api.security;

import com.neurofit.api.model.Rol;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

    private static String claveAleatoria(int bytes) {
        byte[] b = new byte[bytes];
        new java.security.SecureRandom().nextBytes(b);
        return Base64.getEncoder().encodeToString(b);
    }

    @Test
    @DisplayName("el token lleva el correo y el rol")
    void generaYValida() {
        JwtUtil util = new JwtUtil(claveAleatoria(48), 60);
        var claims = util.validar(util.generateToken("admin@neurofit.pe", Rol.ADMIN));
        assertThat(claims.getSubject()).isEqualTo("admin@neurofit.pe");
        assertThat(claims.get("rol", String.class)).isEqualTo("ADMIN");
        assertThat(util.getExpiracionSegundos()).isEqualTo(3600);
    }

    @Test
    @DisplayName("un token firmado con otra clave se rechaza")
    void otraClave() {
        String token = new JwtUtil(claveAleatoria(48), 60).generateToken("a@b.pe", Rol.ADMIN);
        JwtUtil otra = new JwtUtil(claveAleatoria(48), 60);
        assertThatThrownBy(() -> otra.validar(token)).isInstanceOf(SignatureException.class);
    }

    @Test
    @DisplayName("un token expirado se rechaza")
    void expirado() {
        JwtUtil util = new JwtUtil(claveAleatoria(48), -1);
        String token = util.generateToken("a@b.pe", Rol.ADMIN);
        assertThatThrownBy(() -> util.validar(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    @DisplayName("no arranca con una clave corta o que no es Base64")
    void claveInvalida() {
        assertThatThrownBy(() -> new JwtUtil(claveAleatoria(16), 60))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("256 bits");
        assertThatThrownBy(() -> new JwtUtil("reemplaza-con-la-salida-de-openssl", 60))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Base64");
    }
}
