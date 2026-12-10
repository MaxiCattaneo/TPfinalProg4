package com.example.TPFINAL.modelos;

import com.fasterxml.jackson.annotation.JsonBackReference;

import jakarta.persistence.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "canchas")
public class Canchas {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;
    private double precioPorHora;

    @Enumerated(EnumType.STRING)
    private Deporte deporte;

    @Enumerated(EnumType.STRING)
    private Superficie superficie;

    // Boolean (y no boolean) para que Hibernate pueda agregar la columna a una tabla con datos
    private Boolean iluminacion;
    private Boolean techado;

    // null = cancha cargada antes de existir el estado; se la considera ACTIVA
    @Enumerated(EnumType.STRING)
    private Estado estado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "complejo_id")
    @JsonBackReference
    private Complejos complejos;  // Este nombre debe coincidir con el "mappedBy" en Complejo

    public enum Deporte { FUTBOL_5, FUTBOL_7, FUTBOL_11, PADEL, TENIS }

    public enum Superficie { CESPED_SINTETICO, CEMENTO, LADRILLO }

    public enum Estado { ACTIVO, INACTIVO }
}
