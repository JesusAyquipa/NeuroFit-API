package com.neurofit.api.repository;

import com.neurofit.api.model.Cita;
import com.neurofit.api.model.EstadoCita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface CitaRepository extends JpaRepository<Cita, Long>, JpaSpecificationExecutor<Cita> {
    List<Cita> findByPacienteId(Long pacienteId);

    long countByEstado(EstadoCita estado);

    long countByFechaHoraGreaterThanEqualAndFechaHoraLessThanAndEstadoNot(
            LocalDateTime desde, LocalDateTime hasta, EstadoCita estado);
}
