package com.neurofit.api.exception;

/** Parámetros de la petición incoherentes entre sí (p. ej. un rango de fechas invertido). Se traduce a HTTP 400. */
public class SolicitudInvalidaException extends RuntimeException {
    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
