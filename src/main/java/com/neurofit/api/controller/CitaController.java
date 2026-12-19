package com.neurofit.api.controller;

import com.neurofit.api.dto.CitaRequest;
import com.neurofit.api.dto.CitaResponse;
import com.neurofit.api.service.CitaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/citas")
@Tag(name = "Citas", description = "Agendar, editar, cancelar y listar citas")
public class CitaController {

    private final CitaService service;

    public CitaController(CitaService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar todas las citas", description = "Ordenadas por fecha y hora")
    public List<CitaResponse> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una cita")
    public CitaResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @GetMapping("/paciente/{pacienteId}")
    @Operation(summary = "Listar citas por paciente", description = "Historial de citas de un paciente")
    public List<CitaResponse> listarPorPaciente(@PathVariable Long pacienteId) {
        return service.listarPorPaciente(pacienteId);
    }

    @PostMapping
    @Operation(summary = "Agendar una cita", description = "Crea una cita PENDIENTE para un paciente y servicio existentes")
    public ResponseEntity<CitaResponse> agendar(@Valid @RequestBody CitaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.agendar(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar una cita", description = "Cambia paciente, servicio, fecha o motivo. No aplica a citas canceladas o completadas")
    public CitaResponse actualizar(@PathVariable Long id, @Valid @RequestBody CitaRequest request) {
        return service.actualizar(id, request);
    }

    @PatchMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar una cita", description = "Cambia el estado a CANCELADA conservando el historial")
    public CitaResponse cancelar(@PathVariable Long id) {
        return service.cancelar(id);
    }
}
