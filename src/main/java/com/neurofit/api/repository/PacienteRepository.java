package com.neurofit.api.repository;

import com.neurofit.api.model.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PacienteRepository extends JpaRepository<Paciente, Long> {
    // ¡Con solo heredar de JpaRepository, ya tenemos los métodos save(), findAll(), findById(), delete() gratis!
    Optional<Paciente> findByDni(String dni);
}