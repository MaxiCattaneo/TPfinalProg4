package com.example.TPFINAL.servicios.pago;

import com.example.TPFINAL.excepciones.PagoRechazadoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.UUID;

/** Mercado Pago simulado: aprueba siempre, salvo que se pida explícitamente un rechazo de prueba. */
@Service
public class MercadoPagoSimulado implements PasarelaPago {

    private static final Logger log = LoggerFactory.getLogger(MercadoPagoSimulado.class);

    // Poné pago.simulado.permitir-rechazo=false en application.properties para ignorar el rechazo forzado
    @Value("${pago.simulado.permitir-rechazo:true}")
    private boolean permitirRechazo;

    @Override
    public ResultadoPago cobrar(String medioPago, double monto, String descripcion, boolean simularRechazo) {
        if (!MERCADO_PAGO.equals(medioPago)) {
            throw new PagoRechazadoException("No se pudo procesar el pago.");
        }
        if (simularRechazo && permitirRechazo) {
            log.info("[MercadoPago simulado] pago RECHAZADO ({} - ${})", descripcion, monto);
            throw new PagoRechazadoException("No se pudo procesar el pago.");
        }
        String referencia = "MP-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(Locale.ROOT);
        log.info("[MercadoPago simulado] pago APROBADO {} ({} - ${})", referencia, descripcion, monto);
        return new ResultadoPago(referencia, "APROBADO");
    }

    @Override
    public void reembolsar(String referencia) {
        log.info("[MercadoPago simulado] reembolso del pago {}", referencia);
    }
}
