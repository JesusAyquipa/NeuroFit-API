package com.neurofit.api;

import com.neurofit.api.model.Rol;
import com.neurofit.api.model.Servicio;
import com.neurofit.api.repository.ServicioRepository;
import com.neurofit.api.security.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Flujo completo contra H2: registrar paciente → agendar → editar → cancelar → no se puede editar. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CitaFlujoIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JwtUtil jwtUtil;
    @Autowired ServicioRepository servicioRepository;

    @Test
    @DisplayName("ciclo de vida de una cita")
    void cicloDeVida() throws Exception {
        String bearer = "Bearer " + jwtUtil.generateToken("admin@neurofit.pe", Rol.ADMIN);
        Servicio s = new Servicio();
        s.setNombre("Evaluación Inicial");
        s.setPrecio(80.0);
        s.setDuracionMinutos(45);
        Long servicioId = servicioRepository.save(s).getId();

        // Registro público del paciente (como lo hace el formulario web)
        String paciente = mvc.perform(post("/api/pacientes").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"Ana","apellidos":"Torres","dni":"12345678","telefono":"999 888 777","correo":"ana@correo.com"}
                        """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long pacienteId = idDe(paciente);

        // Registro con datos inválidos
        mvc.perform(post("/api/pacientes").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"","apellidos":"Torres","dni":"12","correo":"no-es-correo"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.dni").exists())
                .andExpect(jsonPath("$.errores.correo").exists());

        String fecha = LocalDateTime.now().plusDays(5).withNano(0).toString();
        String cuerpo = """
                {"pacienteId":%d,"servicioId":%d,"fechaHora":"%s","motivo":"%s"}
                """;

        String cita = mvc.perform(post("/api/citas").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo.formatted(pacienteId, servicioId, fecha, "Dolor lumbar")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.pacienteNombre").value("Ana Torres"))
                .andReturn().getResponse().getContentAsString();
        long citaId = idDe(cita);

        mvc.perform(put("/api/citas/" + citaId).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo.formatted(pacienteId, servicioId, fecha, "Control de evolución")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.motivo").value("Control de evolución"));

        mvc.perform(put("/api/citas/" + citaId).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo.formatted(pacienteId, 999, fecha, "Servicio inexistente")))
                .andExpect(status().isNotFound());

        mvc.perform(patch("/api/citas/" + citaId + "/cancelar").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));

        mvc.perform(put("/api/citas/" + citaId).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo.formatted(pacienteId, servicioId, fecha, "Otro cambio")))
                .andExpect(status().isConflict());

        // Filtros y resumen contra la base real (H2)
        String dia = fecha.substring(0, 10);
        mvc.perform(get("/api/citas").param("estado", "CANCELADA").param("desde", dia).param("hasta", dia)
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/citas").param("estado", "PENDIENTE").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/citas/resumen").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canceladas").value(1))
                .andExpect(jsonPath("$.pendientes").value(0))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.pacientes").value(1));

        mvc.perform(get("/api/citas/paciente/" + pacienteId).header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("CANCELADA"));
    }

    private static long idDe(String json) {
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(json);
        if (!m.find()) throw new AssertionError("Respuesta sin id: " + json);
        return Long.parseLong(m.group(1));
    }
}
