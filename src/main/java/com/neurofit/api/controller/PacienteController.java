package com.neurofit.api.controller;

import com.neurofit.api.model.Paciente;
import com.neurofit.api.repository.PacienteRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pacientes")
public class PacienteController {

    private final PacienteRepository repository;

    // Inyección de dependencias a través del constructor
    public PacienteController(PacienteRepository repository) {
        this.repository = repository;
    }

    // Método GET para listar todos los pacientes
    @GetMapping
    public List<Paciente> listarTodos() {
        return repository.findAll();
    }

    // Método POST para registrar un nuevo paciente
    @PostMapping
    public Paciente registrar(@RequestBody Paciente paciente) {
        return repository.save(paciente);
    }
}