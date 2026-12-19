package com.neurofit.api.dto;

/** Totales para el panel de inicio del administrador. "hoy" excluye las citas canceladas. */
public record ResumenCitas(
        long pendientes,
        long hoy,
        long canceladas,
        long total,
        long pacientes
) {}
