package com.example.TPFINAL.excepciones;

import java.util.Map;

/** Datos faltantes o con formato inválido (HTTP 400). Lleva un mensaje por campo. */
public class ValidacionException extends RuntimeException {
    private final Map<String, String> errores;

    public ValidacionException(Map<String, String> errores) {
        super("Datos inválidos");
        this.errores = errores;
    }

    public Map<String, String> getErrores() {
        return errores;
    }
}
