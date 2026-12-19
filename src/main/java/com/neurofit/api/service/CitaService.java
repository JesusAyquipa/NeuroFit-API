package com.neurofit.api.service;

import com.neurofit.api.dto.CitaRequest;
import com.neurofit.api.dto.CitaResponse;
import com.neurofit.api.exception.OperacionNoPermitidaException;
import com.neurofit.api.exception.RecursoNoEncontradoException;
import com.neurofit.api.mapper.CitaMapper;
import com.neurofit.api.model.Cita;
import com.neurofit.api.model.EstadoCita;
import com.neurofit.api.model.Paciente;
import com.neurofit.api.model.Servicio;
import com.neurofit.api.repository.CitaRepository;
import com.neurofit.api.repository.PacienteRepository;
import com.neurofit.api.repository.ServicioRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CitaService {

    private final CitaRepository citaRepository;
    private final PacienteRepository pacienteRepository;
    private final ServicioRepository servicioRepository;
    private final CitaMapper mapper;

    public CitaService(CitaRepository citaRepository, PacienteRepository pacienteRepository,
                       ServicioRepository servicioRepository, CitaMapper mapper) {
        this.citaRepository = citaRepository;
        this.pacienteRepository = pacienteRepository;
        this.servicioRepository = servicioRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<CitaResponse> listar() {
        return citaRepository.findAll(Sort.by("fechaHora")).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CitaResponse obtener(Long id) {
        return mapper.toResponse(buscar(id));
    }

    @Transactional(readOnly = true)
    public List<CitaResponse> listarPorPaciente(Long pacienteId) {
        if (!pacienteRepository.existsById(pacienteId)) {
            throw new RecursoNoEncontradoException("Paciente", pacienteId);
        }
        return citaRepository.findByPacienteId(pacienteId).stream().map(mapper::toResponse).toList();
    }

    @Transactional
    public CitaResponse agendar(CitaRequest request) {
        Cita cita = new Cita();
        aplicar(request, cita);
        cita.setEstado(EstadoCita.PENDIENTE);
        return mapper.toResponse(citaRepository.save(cita));
    }

    /** Edita paciente, servicio, fecha y motivo. No se permite sobre citas canceladas o completadas. */
    @Transactional
    public CitaResponse actualizar(Long id, CitaRequest request) {
        Cita cita = buscar(id);
        if (cita.getEstado() == EstadoCita.CANCELADA || cita.getEstado() == EstadoCita.COMPLETADA) {
            throw new OperacionNoPermitidaException(
                    "No se puede editar una cita en estado " + cita.getEstado());
        }
        aplicar(request, cita);
        return mapper.toResponse(citaRepository.save(cita));
    }

    /** Cancela la cita (borrado lógico: se conserva el historial). */
    @Transactional
    public CitaResponse cancelar(Long id) {
        Cita cita = buscar(id);
        switch (cita.getEstado()) {
            case CANCELADA -> throw new OperacionNoPermitidaException("La cita ya está cancelada");
            case COMPLETADA -> throw new OperacionNoPermitidaException("No se puede cancelar una cita completada");
            default -> cita.setEstado(EstadoCita.CANCELADA);
        }
        return mapper.toResponse(citaRepository.save(cita));
    }

    private void aplicar(CitaRequest request, Cita cita) {
        Paciente paciente = pacienteRepository.findById(request.pacienteId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Paciente", request.pacienteId()));
        Servicio servicio = servicioRepository.findById(request.servicioId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio", request.servicioId()));
        cita.setPaciente(paciente);
        cita.setServicio(servicio);
        cita.setFechaHora(request.fechaHora());
        cita.setMotivo(request.motivo().trim());
    }

    private Cita buscar(Long id) {
        return citaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita", id));
    }
}
