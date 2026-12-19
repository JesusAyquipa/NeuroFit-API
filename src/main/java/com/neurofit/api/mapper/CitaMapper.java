package com.neurofit.api.mapper;

import com.neurofit.api.dto.CitaDTO;
import com.neurofit.api.model.Cita;
import org.springframework.stereotype.Component;

@Component
public class CitaMapper {

    public Cita toEntity(CitaDTO dto) {
        if (dto == null) {
            return null;
        }
        Cita cita = new Cita();
        cita.setFechaHora(dto.fechaHora());
        cita.setMotivo(dto.motivo());
        // El estado PENDIENTE, paciente y servicio se asignan separadamente
        return cita;
    }

    public CitaDTO toDTO(Cita entidad) {
        if (entidad == null) {
            return null;
        }
        Long pacienteId = (entidad.getPaciente() != null) ? entidad.getPaciente().getId() : null;
        Long servicioId = (entidad.getServicio() != null) ? entidad.getServicio().getId() : null;
        
        return new CitaDTO(
            pacienteId,
            servicioId,
            entidad.getFechaHora(),
            entidad.getMotivo()
        );
    }
}
