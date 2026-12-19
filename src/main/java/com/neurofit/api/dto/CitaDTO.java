package com.neurofit.api.dto;

import java.time.LocalDateTime;

public record CitaDTO(
    Long pacienteId,
    Long servicioId,
    LocalDateTime fechaHora,
    String motivo
) {}
