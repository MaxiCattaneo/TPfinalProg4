package com.example.TPFINAL.excepciones;

/** Regla de negocio violada, por ejemplo cancha duplicada o con reservas futuras (HTTP 409). */
public class ConflictoException extends RuntimeException {
    private final String campo;

    public ConflictoException(String mensaje) {
        this(null, mensaje);
    }

    public ConflictoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
