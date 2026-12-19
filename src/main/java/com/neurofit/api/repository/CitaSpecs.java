package com.neurofit.api.repository;

import com.neurofit.api.model.Cita;
import com.neurofit.api.model.EstadoCita;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

/** Filtros combinables para el listado de citas. Un parámetro nulo no filtra. */
public final class CitaSpecs {

    private CitaSpecs() {
    }

    public static Specification<Cita> conEstado(EstadoCita estado) {
        return (root, query, cb) -> estado == null ? null : cb.equal(root.get("estado"), estado);
    }

    /** Desde el inicio del día indicado (inclusive). */
    public static Specification<Cita> desde(LocalDate fecha) {
        return (root, query, cb) -> fecha == null ? null
                : cb.greaterThanOrEqualTo(root.get("fechaHora"), fecha.atStartOfDay());
    }

    /** Hasta el final del día indicado (inclusive). */
    public static Specification<Cita> hasta(LocalDate fecha) {
        return (root, query, cb) -> fecha == null ? null
                : cb.lessThan(root.get("fechaHora"), fecha.plusDays(1).atStartOfDay());
    }
}
