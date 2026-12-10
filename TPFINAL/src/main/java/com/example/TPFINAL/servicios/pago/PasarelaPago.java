package com.example.TPFINAL.servicios.pago;

/**
 * Pasarela de pago. Hoy hay una sola implementación SIMULADA ({@link MercadoPagoSimulado}).
 * Para integrar Mercado Pago de verdad se escribe otra clase que implemente esta interfaz
 * (Checkout API con el access token) y se reemplaza la anotada con @Service; el resto no cambia.
 */
public interface PasarelaPago {

    String MERCADO_PAGO = "MERCADO_PAGO";

    /** Cobra el monto. Si la transacción es rechazada lanza PagoRechazadoException. */
    ResultadoPago cobrar(String medioPago, double monto, String descripcion, boolean simularRechazo);

    /** Devuelve el cobro (por ejemplo si el turno se perdió justo después de pagar). */
    void reembolsar(String referencia);

    record ResultadoPago(String referencia, String estado) {
    }
}
