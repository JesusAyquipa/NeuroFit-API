package com.neurofit.api.mapper;

import com.neurofit.api.dto.CitaResponse;
import com.neurofit.api.model.Cita;
import com.neurofit.api.model.Paciente;
import com.neurofit.api.model.Servicio;
import org.springframework.stereotype.Component;

@Component
public class CitaMapper {

    public CitaResponse toResponse(Cita cita) {
        Paciente p = cita.getPaciente();
        Servicio s = cita.getServicio();
        return new CitaResponse(
                cita.getId(),
                p.getId(),
                p.getNombre() + " " + p.getApellidos(),
                s.getId(),
                s.getNombre(),
                cita.getFechaHora(),
                cita.getMotivo(),
                cita.getEstado()
        );
    }
}
