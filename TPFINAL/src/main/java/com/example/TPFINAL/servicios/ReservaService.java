package com.example.TPFINAL.servicios;

import com.example.TPFINAL.dto.DisponibilidadDTO;
import com.example.TPFINAL.dto.ReservasDTO;
import com.example.TPFINAL.dto.TomarReservasDTO;
import com.example.TPFINAL.excepciones.NoEncontradoException;
import com.example.TPFINAL.excepciones.TurnoNoDisponibleException;
import com.example.TPFINAL.excepciones.ValidacionException;
import com.example.TPFINAL.modelos.*;
import com.example.TPFINAL.repositorios.CanchaRepo;
import com.example.TPFINAL.repositorios.ReservaRepo;
import com.example.TPFINAL.repositorios.TurnoRepo;
import com.example.TPFINAL.repositorios.UsuarioRepo;
import com.example.TPFINAL.servicios.pago.PasarelaPago;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ReservaService {

    static final String MSG_TURNO_NO_DISPONIBLE = "El turno seleccionado ya no está disponible.";

    @Autowired
    private ReservaRepo reservaRepo;

    @Autowired
    private UsuarioRepo usuarioRepo;

    @Autowired
    private CanchaRepo canchaRepo;

    @Autowired
    private TurnoRepo turnoRepo;

    @Autowired
    private DisponibilidadService disponibilidadService;

    @Autowired
    private PasarelaPago pasarelaPago;

    @Autowired
    private NotificacionService notificacionService;

    /**
     * CU2 - pasos 6 a 8: valida, cobra, registra la reserva y devuelve el comprobante con su código.
     *
     * No es @Transactional a propósito: si dos clientes confirman el mismo turno a la vez, el segundo
     * falla en la restricción única al guardar. Esa excepción se atiende acá (reembolso + alternativas),
     * y no se puede hacer eso con una transacción ya marcada para rollback.
     */
    public Reservas crearReserva(TomarReservasDTO dto, String username) {
        validarDatos(dto);

        Usuarios usuario = usuarioRepo.findByUsername(username)
                .orElseThrow(() -> new NoEncontradoException("Usuario no encontrado"));

        Canchas cancha = canchaRepo.findById(dto.getCanchaId())
                .filter(c -> c.getEstado() != Canchas.Estado.INACTIVO)
                .orElseThrow(() -> new NoEncontradoException("La cancha no existe"));

        Turnos turno = turnoRepo.findById(dto.getTurnoId())
                .orElseThrow(() -> new NoEncontradoException("El turno no existe"));

        // 7. Disponibilidad final en tiempo real (antes de cobrar)
        if (disponibilidadService.turnoYaComenzo(dto.getFecha(), turno)
                || !reservaRepo.findByCanchaAndFechaAndTurnoId(cancha, dto.getFecha(), turno.getId()).isEmpty()) {
            throw turnoNoDisponible(cancha, dto.getFecha(), turno);
        }

        // 7. Pago (lanza PagoRechazadoException si la pasarela lo rechaza: no se registra nada)
        double total = disponibilidadService.calcularPrecioTotal(cancha, turno);
        String descripcion = cancha.getComplejos().getNombre() + " - " + cancha.getNombre()
                + " - " + dto.getFecha() + " " + turno.getHoraInicio();
        PasarelaPago.ResultadoPago pago = pasarelaPago.cobrar(
                dto.getMedioPago(), total, descripcion, Boolean.TRUE.equals(dto.getSimularRechazo()));

        // 8. Registro de la reserva
        Reservas reserva = new Reservas();
        reserva.setUsuarios(usuario);
        reserva.setCancha(cancha);
        reserva.setTurno(turno);
        reserva.setFecha(dto.getFecha());
        reserva.setCodigo(generarCodigo());
        reserva.setPrecioTotal(total);
        reserva.setMedioPago(dto.getMedioPago());
        reserva.setPagoReferencia(pago.referencia());
        reserva.setCreadaEn(LocalDateTime.now());

        try {
            reserva = reservaRepo.saveAndFlush(reserva);
        } catch (DataIntegrityViolationException e) {
            // Flujo 7a: otro usuario tomó el turno milisegundos antes
            pasarelaPago.reembolsar(pago.referencia());
            throw turnoNoDisponible(cancha, dto.getFecha(), turno);
        }

        notificacionService.enviarConfirmacion(reserva);
        return reserva;
    }

    public List<Reservas> ReservasPorUsuario(Long usuarioId) {
        return reservaRepo.findByUsuariosId(usuarioId);
    }

    public List<Reservas> obtenerReservasPorUsername(String username) {
        Usuarios usuario = usuarioRepo.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado: " + username));
        
        return reservaRepo.findByUsuarios(usuario);
    }
    public List<Reservas> TodasLasReservas() {
        return reservaRepo.findAll();
    }

    public List<ReservasDTO> obtenerTodasComoDTO() {
        return reservaRepo.findAll()
                .stream()
                .map(this::convertirAReservaDTO)
                .collect(Collectors.toList());
    }

    public Reservas buscarReservaPorId(Long id) {
        return reservaRepo.findById(id).orElse(null);
    }

    public ReservasDTO convertirAReservaDTO(Reservas reserva) {
        Canchas cancha = reserva.getCancha();
        return new ReservasDTO(
            reserva.getId(),
            reserva.getFecha(),
            reserva.getUsuarios().getNombre(),                     // nombreUsuario
            cancha.getNombre(),                                    // nombreCancha
            cancha.getComplejos().getNombre(),                     // nombreComplejo
            reserva.getTurno().getHoraInicio(),                    // horaInicio
            reserva.getTurno().getHoraFin(),                       // horaFin
            reserva.getCodigo(),
            reserva.getPrecioTotal(),
            reserva.getMedioPago(),
            cancha.getDeporte() == null ? null : cancha.getDeporte().name()
        );
    }


    @Transactional
    public void cancelarReserva(Long reservaId) {
        reservaRepo.deleteById(reservaId);
    }

    // ---------------------------------------------------------------------

    private void validarDatos(TomarReservasDTO dto) {
        Map<String, String> errores = new LinkedHashMap<>();

        if (dto.getCanchaId() == null) errores.put("canchaId", "Debe seleccionar una cancha");
        if (dto.getTurnoId() == null) errores.put("turnoId", "Debe seleccionar un horario");

        if (dto.getFecha() == null) {
            errores.put("fecha", "El campo Fecha es obligatorio");
        } else if (dto.getFecha().isBefore(LocalDate.now())) {
            errores.put("fecha", "La fecha no puede ser anterior a hoy");
        }

        if (dto.getMedioPago() == null || dto.getMedioPago().isBlank()) {
            errores.put("medioPago", "Debe seleccionar un método de pago");
        } else if (!PasarelaPago.MERCADO_PAGO.equals(dto.getMedioPago())) {
            errores.put("medioPago", "Solo se acepta Mercado Pago");
        }

        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
    }

    private TurnoNoDisponibleException turnoNoDisponible(Canchas cancha, LocalDate fecha, Turnos turno) {
        List<DisponibilidadDTO> alternativas =
                disponibilidadService.alternativasMismoComplejo(cancha.getId(), fecha, turno.getId());
        return new TurnoNoDisponibleException(MSG_TURNO_NO_DISPONIBLE, alternativas);
    }

    private String generarCodigo() {
        String codigo;
        do {
            codigo = "RSV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        } while (reservaRepo.existsByCodigo(codigo));
        return codigo;
    }
}
