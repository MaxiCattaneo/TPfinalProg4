package com.example.TPFINAL.servicios;

import com.example.TPFINAL.modelos.Reservas;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Confirmación al usuario (postcondición del CU2). Por ahora se registra en el log como si fuera un mail;
 * para enviarlo de verdad se agrega spring-boot-starter-mail y se implementa acá.
 */
@Service
public class NotificacionService {

    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);

    public void enviarConfirmacion(Reservas reserva) {
        try {
            log.info("[Notificación simulada] A {}: reserva {} confirmada - {} / {} el {} a las {}",
                    reserva.getUsuarios().getMail(),
                    reserva.getCodigo(),
                    reserva.getCancha().getComplejos().getNombre(),
                    reserva.getCancha().getNombre(),
                    reserva.getFecha(),
                    reserva.getTurno().getHoraInicio());
        } catch (RuntimeException e) {
            // la notificación nunca debe romper una reserva ya confirmada
            log.warn("No se pudo registrar la notificación de la reserva {}", reserva.getCodigo());
        }
    }
}
