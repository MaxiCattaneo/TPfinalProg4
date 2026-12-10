package com.example.TPFINAL.modelos;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonBackReference;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
// La restricción única es la defensa final contra dos reservas simultáneas del mismo turno
@Table(name = "reservas", uniqueConstraints = @UniqueConstraint(
        name = "uk_reserva_cancha_fecha_turno", columnNames = {"cancha_id", "fecha", "turno_id"}))
public class Reservas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Auto genera id
    private Long id;

    private LocalDate fecha;

    // Datos del comprobante (CU2). Boxed/nullable para que las reservas anteriores sigan siendo válidas.
    @Column(unique = true)
    private String codigo;

    // Precio al momento de reservar: un cambio de precio posterior (CU1) no afecta reservas ya hechas
    private Double precioTotal;

    private String medioPago;

    private String pagoReferencia;

    private LocalDateTime creadaEn;

    @ManyToOne(fetch = FetchType.EAGER)  // para evitar problemas de carga perezosa en REST
    @JoinColumn(name = "usuario_id", nullable = false)
    @JsonBackReference

    private Usuarios usuarios;
    
    public void setUsuario(Usuarios usuario) {
        this.usuarios = usuario;
    }

    public Usuarios getUsuario() {
        return usuarios;
    }

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "cancha_id", nullable = false)
    @JsonBackReference
    private Canchas cancha;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "turno_id", nullable = false)
    @JsonBackReference
    private Turnos turno;
}
