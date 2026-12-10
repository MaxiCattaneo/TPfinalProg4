package com.example.TPFINAL.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReservasDTO {
    private Long id;
    private LocalDate fecha;
    private String nombreUsuario;
    private String nombreCancha;
    private String nombreComplejo;
    private LocalTime horaInicio;

    // Comprobante (CU2). Las reservas viejas, anteriores al CU2, tienen estos datos en null.
    private LocalTime horaFin;
    private String codigo;
    private Double precioTotal;
    private String medioPago;
    private String deporte;
}
