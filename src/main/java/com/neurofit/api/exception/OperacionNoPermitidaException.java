package com.neurofit.api.exception;

/** Regla de negocio incumplida (p. ej. editar una cita cancelada). Se traduce a HTTP 409. */
public class OperacionNoPermitidaException extends RuntimeException {
    public OperacionNoPermitidaException(String mensaje) {
        super(mensaje);
    }
}
