package com.neurofit.api.controller;

import com.neurofit.api.model.Servicio;
import com.neurofit.api.repository.ServicioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/servicios")
@CrossOrigin(origins = "*")
@Tag(name = "Servicios", description = "Operaciones sobre los servicios y tratamientos")
public class ServicioController {

    private final ServicioRepository repository;

    public ServicioController(ServicioRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    @Operation(summary = "Listar servicios", description = "Obtiene la lista de todos los servicios disponibles (público)")
    public ResponseEntity<List<Servicio>> listarTodos() {
        return ResponseEntity.ok(repository.findAll());
    }

    @PostMapping
    @Operation(summary = "Crear un servicio", description = "Agrega un nuevo servicio al catálogo (privado)")
    public ResponseEntity<Servicio> crear(@RequestBody Servicio servicio) {
        return ResponseEntity.ok(repository.save(servicio));
    }
}
