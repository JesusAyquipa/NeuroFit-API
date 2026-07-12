package com.neurofit.api.controller;

import com.neurofit.api.model.Servicio;
import com.neurofit.api.repository.ServicioRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/servicios")
public class ServicioController {

    private final ServicioRepository repository;

    public ServicioController(ServicioRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Servicio> listarTodos() {
        return repository.findAll();
    }

    @PostMapping
    public Servicio registrar(@RequestBody Servicio servicio) {
        return repository.save(servicio);
    }
}
