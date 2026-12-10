package com.example.TPFINAL.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/** Un turno libre de una cancha concreta: lo que el cliente ve en el listado de resultados. */
public record DisponibilidadDTO(
        Long complejoId,
        String complejoNombre,
        String ubicacion,
        Long canchaId,
        String canchaNombre,
        String deporte,
        String superficie,
        Double precioPorHora,
        Boolean iluminacion,
        Boolean techado,
        Long turnoId,
        LocalTime horaInicio,
        LocalTime horaFin,
        LocalDate fecha,
        Double precioTotal) {
}
