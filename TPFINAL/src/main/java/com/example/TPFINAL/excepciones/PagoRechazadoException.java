package com.example.TPFINAL.excepciones;

/** La pasarela de pago rechazó la transacción (HTTP 402). */
public class PagoRechazadoException extends RuntimeException {
    public PagoRechazadoException(String mensaje) {
        super(mensaje);
    }
}
