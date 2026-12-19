package com.neurofit.api.controller;

import com.neurofit.api.dto.PacienteRequest;
import com.neurofit.api.dto.PacienteResponse;
import com.neurofit.api.service.PacienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pacientes")
@Tag(name = "Pacientes", description = "Operaciones relacionadas con los pacientes de la clínica")
public class PacienteController {

    private final PacienteService service;

    public PacienteController(PacienteService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar pacientes")
    public List<PacienteResponse> listar() {
        return service.listar();
    }

    @PostMapping
    @Operation(summary = "Registra o actualiza un paciente",
            description = "Si el DNI ya existe, actualiza sus datos de contacto. Si no, crea un nuevo registro.")
    public ResponseEntity<PacienteResponse> registrar(@Valid @RequestBody PacienteRequest request) {
        return ResponseEntity.ok(service.registrarOActualizar(request));
    }
}
