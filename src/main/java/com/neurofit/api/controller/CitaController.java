package com.neurofit.api.controller;

import com.neurofit.api.dto.CitaDTO;
import com.neurofit.api.mapper.CitaMapper;
import com.neurofit.api.model.Cita;
import com.neurofit.api.model.Paciente;
import com.neurofit.api.model.Servicio;
import com.neurofit.api.repository.CitaRepository;
import com.neurofit.api.repository.PacienteRepository;
import com.neurofit.api.repository.ServicioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/citas")
@CrossOrigin(origins = "*")
@Tag(name = "Citas", description = "Operaciones para agendar y listar citas médicas")
public class CitaController {

    private final CitaRepository citaRepository;
    private final PacienteRepository pacienteRepository;
    private final ServicioRepository servicioRepository;
    private final CitaMapper mapper;

    public CitaController(CitaRepository citaRepository, PacienteRepository pacienteRepository, ServicioRepository servicioRepository, CitaMapper mapper) {
        this.citaRepository = citaRepository;
        this.pacienteRepository = pacienteRepository;
        this.servicioRepository = servicioRepository;
        this.mapper = mapper;
    }

    @PostMapping
    @Operation(summary = "Agendar una cita", description = "Crea una nueva cita para un paciente y servicio existentes")
    public ResponseEntity<?> agendar(@RequestBody CitaDTO citaDTO) {
        Optional<Paciente> pacienteOpt = pacienteRepository.findById(citaDTO.pacienteId());
        if (pacienteOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Paciente no encontrado");
        }

        Optional<Servicio> servicioOpt = servicioRepository.findById(citaDTO.servicioId());
        if (servicioOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Servicio no encontrado");
        }

        Cita cita = mapper.toEntity(citaDTO);
        cita.setPaciente(pacienteOpt.get());
        cita.setServicio(servicioOpt.get());
        
        Cita citaGuardada = citaRepository.save(cita);
        return ResponseEntity.ok(mapper.toDTO(citaGuardada));
    }

    @GetMapping("/paciente/{pacienteId}")
    @Operation(summary = "Listar citas por paciente", description = "Devuelve el historial de citas de un paciente específico")
    public ResponseEntity<List<CitaDTO>> listarPorPaciente(@PathVariable Long pacienteId) {
        List<Cita> citas = citaRepository.findByPacienteId(pacienteId);
        List<CitaDTO> citasDTO = citas.stream()
                .map(mapper::toDTO)
                .collect(Collectors.toList());
                
        return ResponseEntity.ok(citasDTO);
    }
}
