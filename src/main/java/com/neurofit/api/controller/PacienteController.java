package com.neurofit.api.controller;

import com.neurofit.api.dto.PacienteDTO;
import com.neurofit.api.mapper.PacienteMapper;
import com.neurofit.api.model.Paciente;
import com.neurofit.api.repository.PacienteRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/pacientes")
@CrossOrigin(origins = "*")
@Tag(name = "Pacientes", description = "Operaciones relacionadas con los pacientes de la clínica")
public class PacienteController {

    private final PacienteRepository repository;
    private final PacienteMapper mapper;

    // Inyección de dependencias a través del constructor
    public PacienteController(PacienteRepository repository, PacienteMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    // Método GET para listar todos los pacientes
    @GetMapping
    public List<Paciente> listarTodos() {
        return repository.findAll();
    }

    // Método POST para registrar un nuevo paciente o actualizarlo si el DNI ya existe
    @PostMapping
    @Operation(summary = "Registra o actualiza un paciente", description = "Recibe un DTO de paciente. Si el DNI ya existe, actualiza sus datos de contacto. Si no, crea un nuevo registro.")
    public ResponseEntity<PacienteDTO> registrar(@RequestBody PacienteDTO pacienteDTO) {
        Optional<Paciente> pacienteExistente = repository.findByDni(pacienteDTO.dni());
        Paciente pacienteGuardado;

        if (pacienteExistente.isPresent()) {
            Paciente p = pacienteExistente.get();
            p.setNombre(pacienteDTO.nombre());
            p.setApellidos(pacienteDTO.apellidos());
            p.setTelefono(pacienteDTO.telefono());
            p.setCorreo(pacienteDTO.correo());
            p.setFechaNacimiento(pacienteDTO.fechaNacimiento());
            
            // Actualiza y guarda
            pacienteGuardado = repository.save(p);
        } else {
            // Convierte de DTO a entidad y guarda el nuevo paciente
            Paciente nuevoPaciente = mapper.toEntity(pacienteDTO);
            pacienteGuardado = repository.save(nuevoPaciente);
        }

        // Convierte la entidad guardada a DTO y la devuelve con status 200 OK
        return ResponseEntity.ok(mapper.toDTO(pacienteGuardado));
    }
}