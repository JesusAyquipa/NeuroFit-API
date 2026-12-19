package com.neurofit.api.controller;

import com.neurofit.api.dto.CitaRequest;
import com.neurofit.api.dto.CitaResponse;
import com.neurofit.api.dto.ResumenCitas;
import com.neurofit.api.model.EstadoCita;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.format.annotation.DateTimeFormat;
import com.neurofit.api.service.CitaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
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
    @Operation(summary = "Listar citas", description = "Ordenadas por fecha y hora. Filtros opcionales por estado y rango de fechas (inclusivo)")
    public List<CitaResponse> listar(
            @Parameter(description = "PENDIENTE, CONFIRMADA, COMPLETADA o CANCELADA") @RequestParam(required = false) EstadoCita estado,
            @Parameter(description = "Fecha inicial, AAAA-MM-DD") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final, AAAA-MM-DD") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return service.listar(estado, desde, hasta);
    }

    @GetMapping("/resumen")
    @Operation(summary = "Resumen de citas", description = "Totales para el panel: pendientes, de hoy (sin canceladas), canceladas, total y pacientes")
    public ResumenCitas resumen() {
        return service.resumen();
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
