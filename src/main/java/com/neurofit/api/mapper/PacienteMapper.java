package com.neurofit.api.mapper;

import com.neurofit.api.dto.PacienteRequest;
import com.neurofit.api.dto.PacienteResponse;
import com.neurofit.api.model.Paciente;
import org.springframework.stereotype.Component;

@Component
public class PacienteMapper {

    public Paciente toEntity(PacienteRequest dto) {
        Paciente paciente = new Paciente();
        copiar(dto, paciente);
        return paciente;
    }

    /** Copia los datos editables de la petición sobre una entidad existente. */
    public void copiar(PacienteRequest dto, Paciente paciente) {
        paciente.setNombre(dto.nombre().trim());
        paciente.setApellidos(dto.apellidos().trim());
        paciente.setDni(dto.dni().trim());
        paciente.setTelefono(dto.telefono());
        paciente.setCorreo(dto.correo());
        paciente.setFechaNacimiento(dto.fechaNacimiento());
    }

    public PacienteResponse toResponse(Paciente entidad) {
        return new PacienteResponse(
                entidad.getId(),
                entidad.getNombre(),
                entidad.getApellidos(),
                entidad.getDni(),
                entidad.getTelefono(),
                entidad.getCorreo(),
                entidad.getFechaNacimiento()
        );
    }
}
