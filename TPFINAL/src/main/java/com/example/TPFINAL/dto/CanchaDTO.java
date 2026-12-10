package com.example.TPFINAL.dto;

public record CanchaDTO(
        Long id,
        String deporte,
        String nombre,
        String superficie,
        Double precioPorHora,
        Boolean iluminacion,
        Boolean techado,
        String estado,
        Long complejoId) {
}
