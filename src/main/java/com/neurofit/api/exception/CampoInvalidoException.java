package com.neurofit.api.exception;

/** Regla de validación que depende del estado guardado (no expresable con anotaciones). Se traduce a 400 con el campo. */
public class CampoInvalidoException extends RuntimeException {
    private final String campo;

    public CampoInvalidoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
