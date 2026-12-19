package com.neurofit.api.service;

import com.neurofit.api.dto.PacienteRequest;
import com.neurofit.api.dto.PacienteResponse;
import com.neurofit.api.mapper.PacienteMapper;
import com.neurofit.api.model.Paciente;
import com.neurofit.api.repository.PacienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PacienteService {

    private final PacienteRepository repository;
    private final PacienteMapper mapper;

    public PacienteService(PacienteRepository repository, PacienteMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<PacienteResponse> listar() {
        return repository.findAll().stream().map(mapper::toResponse).toList();
    }

    /** Registra un paciente nuevo o, si el DNI ya existe, actualiza sus datos de contacto. */
    @Transactional
    public PacienteResponse registrarOActualizar(PacienteRequest request) {
        Paciente paciente = repository.findByDni(request.dni().trim())
                .orElseGet(Paciente::new);
        mapper.copiar(request, paciente);
        return mapper.toResponse(repository.save(paciente));
    }
}
