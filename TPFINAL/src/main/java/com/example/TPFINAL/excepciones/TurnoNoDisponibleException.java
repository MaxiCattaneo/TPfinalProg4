package com.example.TPFINAL.excepciones;

import com.example.TPFINAL.dto.DisponibilidadDTO;

import java.util.List;

/** El turno ya fue tomado (por concurrencia) o ya pasó (HTTP 409). Lleva alternativas similares. */
public class TurnoNoDisponibleException extends RuntimeException {
    private final List<DisponibilidadDTO> alternativas;

    public TurnoNoDisponibleException(String mensaje, List<DisponibilidadDTO> alternativas) {
        super(mensaje);
        this.alternativas = alternativas;
    }

    public List<DisponibilidadDTO> getAlternativas() {
        return alternativas;
    }
}
