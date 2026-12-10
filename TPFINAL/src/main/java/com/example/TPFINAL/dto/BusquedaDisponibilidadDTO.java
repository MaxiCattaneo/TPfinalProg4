package com.example.TPFINAL.dto;

import java.util.List;

/**
 * Resultado de la búsqueda. Si no hay coincidencia exacta, "resultados" viene vacío,
 * "mensaje" explica por qué y "alternativas" trae el mismo deporte y localidad en horarios cercanos.
 */
public record BusquedaDisponibilidadDTO(
        List<DisponibilidadDTO> resultados,
        List<DisponibilidadDTO> alternativas,
        String mensaje) {
}
