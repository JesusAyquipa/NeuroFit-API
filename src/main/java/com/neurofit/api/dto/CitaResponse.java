package com.neurofit.api.dto;

import com.neurofit.api.model.EstadoCita;

import java.time.LocalDateTime;

public record CitaResponse(
        Long id,
        Long pacienteId,
        String pacienteNombre,
        Long servicioId,
        String servicioNombre,
        LocalDateTime fechaHora,
        String motivo,
        EstadoCita estado
) {}
