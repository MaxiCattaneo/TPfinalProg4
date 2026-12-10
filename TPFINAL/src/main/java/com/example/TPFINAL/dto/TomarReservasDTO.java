package com.example.TPFINAL.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TomarReservasDTO {
    private Long canchaId;
    private Long turnoId;
    private LocalDate fecha;

    /** Único valor aceptado: MERCADO_PAGO */
    private String medioPago;

    /** Solo para pruebas: fuerza que la pasarela simulada rechace el pago (flujo alternativo 7b). */
    private Boolean simularRechazo;
}
