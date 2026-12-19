package com.neurofit.api.mapper;

import com.neurofit.api.dto.PacienteDTO;
import com.neurofit.api.model.Paciente;
import org.springframework.stereotype.Component;

@Component
public class PacienteMapper {

    public Paciente toEntity(PacienteDTO dto) {
        if (dto == null) {
            return null;
        }
        Paciente paciente = new Paciente();
        paciente.setNombre(dto.nombre());
        paciente.setApellidos(dto.apellidos());
        paciente.setDni(dto.dni());
        paciente.setTelefono(dto.telefono());
        paciente.setCorreo(dto.correo());
        paciente.setFechaNacimiento(dto.fechaNacimiento());
        return paciente;
    }

    public PacienteDTO toDTO(Paciente entidad) {
        if (entidad == null) {
            return null;
        }
        return new PacienteDTO(
            entidad.getNombre(),
            entidad.getApellidos(),
            entidad.getDni(),
            entidad.getTelefono(),
            entidad.getCorreo(),
            entidad.getFechaNacimiento()
        );
    }
}
