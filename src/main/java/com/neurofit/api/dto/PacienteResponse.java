package com.neurofit.api.dto;

import java.time.LocalDate;

public record PacienteResponse(
        Long id,
        String nombre,
        String apellidos,
        String dni,
        String telefono,
        String correo,
        LocalDate fechaNacimiento
) {}
