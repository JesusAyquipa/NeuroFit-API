package com.neurofit.api.dto;

import java.time.LocalDate;

public record PacienteDTO(
    String nombre,
    String apellidos,
    String dni,
    String telefono,
    String correo,
    LocalDate fechaNacimiento
) {}
