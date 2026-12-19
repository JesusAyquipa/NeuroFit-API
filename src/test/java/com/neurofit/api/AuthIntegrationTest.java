package com.neurofit.api;

import com.neurofit.api.model.Rol;
import com.neurofit.api.model.Usuario;
import com.neurofit.api.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Login contra la tabla usuarios (H2) y uso del token emitido. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    static final String PASSWORD = "Clave-de-prueba-123";

    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;

    @BeforeEach
    void setUp() {
        usuarios.deleteAll();
        usuarios.save(new Usuario("admin@neurofit.pe", encoder.encode(PASSWORD), Rol.ADMIN));
        Usuario inactivo = new Usuario("baja@neurofit.pe", encoder.encode(PASSWORD), Rol.ADMIN);
        inactivo.setActivo(false);
        usuarios.save(inactivo);
    }

    private static String login(String correo, String password) {
        return """
                {"correo":"%s","password":"%s"}
                """.formatted(correo, password);
    }

    @Test
    @DisplayName("la contraseña se guarda como hash BCrypt")
    void passwordHasheada() {
        String hash = usuarios.findByCorreoIgnoreCase("admin@neurofit.pe").orElseThrow().getPasswordHash();
        assertThat(hash).startsWith("$2").doesNotContain(PASSWORD);
    }

    @Test
    @DisplayName("login correcto devuelve un token que da acceso a las rutas de ADMIN")
    void loginCorrecto() throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("ADMIN@neurofit.pe", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.rol").value("ADMIN"))
                .andExpect(jsonPath("$.correo").value("admin@neurofit.pe"))
                .andExpect(jsonPath("$.expiraEnSegundos").isNumber())
                .andReturn().getResponse().getContentAsString();

        Matcher m = Pattern.compile("\"token\":\"([^\"]+)\"").matcher(body);
        assertThat(m.find()).isTrue();

        mvc.perform(get("/api/citas").header("Authorization", "Bearer " + m.group(1)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/pacientes").header("Authorization", "Bearer " + m.group(1)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("contraseña errónea, correo inexistente o usuario desactivado: 401 con el mismo mensaje")
    void loginIncorrecto() throws Exception {
        for (String cuerpo : new String[]{
                login("admin@neurofit.pe", "admin123"),
                login("nadie@neurofit.pe", PASSWORD),
                login("baja@neurofit.pe", PASSWORD)}) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos"));
        }
    }

    @Test
    @DisplayName("login sin datos responde 400 con errores por campo")
    void loginInvalido() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login("", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").exists())
                .andExpect(jsonPath("$.errores.password").exists());
    }

    @Test
    @DisplayName("rutas públicas siguen abiertas y las de gestión piden token")
    void rutasPublicasYPrivadas() throws Exception {
        mvc.perform(get("/api/servicios")).andExpect(status().isOk());
        mvc.perform(get("/api/pacientes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/citas")).andExpect(status().isUnauthorized());
    }
}
