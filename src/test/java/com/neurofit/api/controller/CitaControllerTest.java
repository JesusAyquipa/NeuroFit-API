package com.neurofit.api.controller;

import com.neurofit.api.dto.CitaResponse;
import com.neurofit.api.exception.OperacionNoPermitidaException;
import com.neurofit.api.exception.RecursoNoEncontradoException;
import com.neurofit.api.model.EstadoCita;
import com.neurofit.api.model.Rol;
import com.neurofit.api.security.JwtUtil;
import com.neurofit.api.security.SecurityConfig;
import com.neurofit.api.service.CitaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Prueba la capa web: validación con @Valid, traducción de errores del @ControllerAdvice y seguridad. */
@WebMvcTest(CitaController.class)
@Import({SecurityConfig.class, JwtUtil.class})
@ActiveProfiles("test")
class CitaControllerTest {

    @Autowired MockMvc mvc;
    @Autowired JwtUtil jwtUtil;
    @MockitoBean CitaService service;

    String bearer;

    @BeforeEach
    void setUp() {
        bearer = "Bearer " + jwtUtil.generateToken("admin@neurofit.pe", Rol.ADMIN);
    }

    private static String json(String fechaHora, String motivo) {
        return """
                {"pacienteId":1,"servicioId":1,"fechaHora":"%s","motivo":"%s"}
                """.formatted(fechaHora, motivo);
    }

    private static String fechaFutura() {
        return LocalDateTime.now().plusDays(2).withNano(0).toString();
    }

    private static CitaResponse respuesta(EstadoCita estado) {
        return new CitaResponse(5L, 1L, "Ana Torres", 1L, "Evaluación Inicial",
                LocalDateTime.now().plusDays(2).withNano(0), "Control", estado);
    }

    @Test
    @DisplayName("PUT válido devuelve 200 con la cita editada")
    void editarOk() throws Exception {
        when(service.actualizar(eq(5L), any())).thenReturn(respuesta(EstadoCita.PENDIENTE));

        mvc.perform(put("/api/citas/5").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(fechaFutura(), "Control")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.motivo").value("Control"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));
    }

    @Test
    @DisplayName("PUT con motivo vacío y sin fecha devuelve 400 con el detalle por campo")
    void editarInvalido() throws Exception {
        mvc.perform(put("/api/citas/5").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pacienteId\":1,\"servicioId\":1,\"motivo\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errores.fechaHora").value("La fecha y hora son obligatorias"))
                .andExpect(jsonPath("$.errores.motivo").value("El motivo es obligatorio"))
                .andExpect(jsonPath("$.path").value("/api/citas/5"));
        verify(service, never()).actualizar(any(), any());
    }

    @Test
    @DisplayName("una fecha pasada rechazada por el servicio llega como error del campo fechaHora")
    void fechaPasada() throws Exception {
        when(service.agendar(any())).thenThrow(
                new com.neurofit.api.exception.CampoInvalidoException("fechaHora", "La cita debe programarse en una fecha futura"));

        mvc.perform(post("/api/citas").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json("2020-01-01T10:00:00", "Control")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.fechaHora").value("La cita debe programarse en una fecha futura"));
    }

    @Test
    @DisplayName("JSON mal formado devuelve 400")
    void jsonMalFormado() throws Exception {
        mvc.perform(post("/api/citas").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pacienteId\": \"uno\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    @DisplayName("PATCH cancelar devuelve 200 con estado CANCELADA")
    void cancelarOk() throws Exception {
        when(service.cancelar(5L)).thenReturn(respuesta(EstadoCita.CANCELADA));

        mvc.perform(patch("/api/citas/5/cancelar").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));
    }

    @Test
    @DisplayName("cancelar una cita ya cancelada devuelve 409")
    void cancelarDosVeces() throws Exception {
        when(service.cancelar(5L)).thenThrow(new OperacionNoPermitidaException("La cita ya está cancelada"));

        mvc.perform(patch("/api/citas/5/cancelar").header("Authorization", bearer))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La cita ya está cancelada"));
    }

    @Test
    @DisplayName("cita inexistente devuelve 404")
    void noEncontrada() throws Exception {
        when(service.obtener(404L)).thenThrow(new RecursoNoEncontradoException("Cita", 404L));

        mvc.perform(get("/api/citas/404").header("Authorization", bearer))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No se encontró Cita con id 404"));
    }

    @Test
    @DisplayName("id no numérico devuelve 400")
    void idInvalido() throws Exception {
        mvc.perform(get("/api/citas/abc").header("Authorization", bearer))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /api/citas pasa los filtros de estado y fechas al servicio")
    void listarConFiltros() throws Exception {
        when(service.listar(EstadoCita.PENDIENTE, java.time.LocalDate.of(2026, 12, 1), java.time.LocalDate.of(2026, 12, 31)))
                .thenReturn(java.util.List.of(respuesta(EstadoCita.PENDIENTE)));

        mvc.perform(get("/api/citas").param("estado", "PENDIENTE").param("desde", "2026-12-01").param("hasta", "2026-12-31")
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("PENDIENTE"));
    }

    @Test
    @DisplayName("estado o fecha con formato inválido devuelven 400")
    void filtrosInvalidos() throws Exception {
        mvc.perform(get("/api/citas").param("estado", "ATENDIDA").header("Authorization", bearer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Valor inválido para 'estado': ATENDIDA"));
        mvc.perform(get("/api/citas").param("desde", "18/12/2026").header("Authorization", bearer))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("sin token responde 401 con formato ApiError")
    void sinToken() throws Exception {
        mvc.perform(patch("/api/citas/5/cancelar"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/citas/5/cancelar"));
        verify(service, never()).cancelar(any());
    }

    @Test
    @DisplayName("token manipulado o mal formado responde 401")
    void tokenInvalido() throws Exception {
        // Mismo header y firma, pero payload cambiado (otro sujeto): la firma ya no coincide
        String[] partes = bearer.substring(7).split("\\.");
        String payloadFalso = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"intruso@x.com\",\"rol\":\"ADMIN\"}".getBytes());
        mvc.perform(get("/api/citas").header("Authorization",
                        "Bearer " + partes[0] + "." + payloadFalso + "." + partes[2]))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/citas").header("Authorization", "Bearer no-es-un-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("usuario autenticado sin rol ADMIN responde 403")
    void sinRolAdmin() throws Exception {
        mvc.perform(get("/api/citas").with(user("recepcion@neurofit.pe").roles("RECEPCION")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("No tienes permisos para esta operación"));
    }
}
