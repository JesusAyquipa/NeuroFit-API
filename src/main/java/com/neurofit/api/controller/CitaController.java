package com.neurofit.api.controller;

import com.neurofit.api.model.Cita;
import com.neurofit.api.repository.CitaRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/citas")
public class CitaController {

    private final CitaRepository repository;

    public CitaController(CitaRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Cita> listarTodas() {
        return repository.findAll();
    }

    @PostMapping
    public Cita registrar(@RequestBody Cita cita) {
        return repository.save(cita);
    }
}
