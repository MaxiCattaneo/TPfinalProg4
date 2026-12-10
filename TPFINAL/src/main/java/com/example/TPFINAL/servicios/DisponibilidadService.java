package com.example.TPFINAL.servicios;

import com.example.TPFINAL.dto.BusquedaDisponibilidadDTO;
import com.example.TPFINAL.dto.DisponibilidadDTO;
import com.example.TPFINAL.excepciones.ValidacionException;
import com.example.TPFINAL.modelos.Canchas;
import com.example.TPFINAL.modelos.Reservas;
import com.example.TPFINAL.modelos.Turnos;
import com.example.TPFINAL.repositorios.CanchaRepo;
import com.example.TPFINAL.repositorios.ReservaRepo;
import com.example.TPFINAL.repositorios.TurnoRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Búsqueda de canchas y horarios libres (CU2, pasos 1 a 3 y flujo "sin resultados"). */
@Service
public class DisponibilidadService {

    // Si no hay coincidencia exacta se ofrecen turnos a +/- 2 horas del pedido
    private static final long VENTANA_ALTERNATIVAS_MINUTOS = 120;
    private static final int MAX_ALTERNATIVAS_MISMO_COMPLEJO = 3;

    @Autowired
    private CanchaRepo canchaRepo;

    @Autowired
    private ReservaRepo reservaRepo;

    @Autowired
    private TurnoRepo turnoRepo;

    @Transactional(readOnly = true)
    public BusquedaDisponibilidadDTO buscar(String ubicacion, String deporteTxt, LocalDate fecha, Long turnoId) {
        Map<String, String> errores = new LinkedHashMap<>();

        Canchas.Deporte deporte = null;
        if (deporteTxt == null || deporteTxt.isBlank()) {
            errores.put("deporte", "El campo Deporte es obligatorio");
        } else {
            try {
                deporte = Canchas.Deporte.valueOf(deporteTxt);
            } catch (IllegalArgumentException e) {
                errores.put("deporte", "El Deporte seleccionado no es válido");
            }
        }

        if (fecha == null) {
            errores.put("fecha", "El campo Fecha es obligatorio");
        } else if (fecha.isBefore(LocalDate.now())) {
            errores.put("fecha", "La fecha no puede ser anterior a hoy");
        }

        Turnos turno = null;
        if (turnoId == null) {
            errores.put("turnoId", "El campo Horario es obligatorio");
        } else {
            turno = turnoRepo.findById(turnoId).orElse(null);
            if (turno == null) {
                errores.put("turnoId", "El Horario seleccionado no es válido");
            }
        }

        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }

        String filtro = ubicacion == null ? "" : ubicacion.trim();
        List<Canchas> candidatas = canchaRepo.buscarActivas(deporte, filtro, Canchas.Estado.INACTIVO);
        Set<String> ocupados = turnosOcupados(candidatas, fecha);

        List<DisponibilidadDTO> exactos = armar(candidatas, List.of(turno), fecha, ocupados);
        if (!exactos.isEmpty()) {
            return new BusquedaDisponibilidadDTO(exactos, List.of(), null);
        }

        // Sin coincidencia exacta: mismo deporte, misma localidad, otro horario (+/- 2 horas)
        final Turnos pedido = turno;
        List<Turnos> cercanos = turnoRepo.findAllByOrderByHoraInicioAsc().stream()
                .filter(t -> !t.getId().equals(pedido.getId()))
                .filter(t -> distanciaMinutos(t, pedido) <= VENTANA_ALTERNATIVAS_MINUTOS)
                .toList();

        List<DisponibilidadDTO> alternativas = new ArrayList<>(armar(candidatas, cercanos, fecha, ocupados));
        alternativas.sort(Comparator
                .comparingLong((DisponibilidadDTO d) -> distanciaMinutos(d.horaInicio(), pedido.getHoraInicio()))
                .thenComparing(DisponibilidadDTO::complejoNombre)
                .thenComparing(DisponibilidadDTO::canchaNombre));

        return new BusquedaDisponibilidadDTO(exactos, alternativas,
                "No se encontraron canchas disponibles para los criterios seleccionados.");
    }

    /**
     * Alternativas cuando el turno elegido se pierde al confirmar:
     * mismo complejo, mismo deporte, mismo día, horarios siguientes.
     */
    @Transactional(readOnly = true)
    public List<DisponibilidadDTO> alternativasMismoComplejo(Long canchaId, LocalDate fecha, Long turnoId) {
        try {
            Canchas base = canchaRepo.findById(canchaId).orElse(null);
            Turnos pedido = turnoRepo.findById(turnoId).orElse(null);
            if (base == null || pedido == null || base.getComplejos() == null) {
                return List.of();
            }
            List<Canchas> delComplejo = canchaRepo
                    .findActivasByComplejo(base.getComplejos().getId(), Canchas.Estado.INACTIVO)
                    .stream()
                    .filter(c -> c.getDeporte() == base.getDeporte())
                    .toList();
            Set<String> ocupados = turnosOcupados(delComplejo, fecha);

            List<Turnos> siguientes = turnoRepo.findAllByOrderByHoraInicioAsc().stream()
                    .filter(t -> t.getHoraInicio().isAfter(pedido.getHoraInicio()))
                    .toList();

            List<DisponibilidadDTO> todas = armar(delComplejo, siguientes, fecha, ocupados);
            todas.sort(Comparator.comparing(DisponibilidadDTO::horaInicio)
                    .thenComparing(DisponibilidadDTO::canchaNombre));
            return todas.size() > MAX_ALTERNATIVAS_MISMO_COMPLEJO
                    ? new ArrayList<>(todas.subList(0, MAX_ALTERNATIVAS_MISMO_COMPLEJO))
                    : todas;
        } catch (RuntimeException e) {
            return List.of();   // las alternativas son un extra: nunca deben tapar el error original
        }
    }

    /** Precio de reservar el turno entero: precio por hora x duración del turno (1 hora si no está definida). */
    public double calcularPrecioTotal(Canchas cancha, Turnos turno) {
        double horas = 1.0;
        if (turno.getHoraInicio() != null && turno.getHoraFin() != null) {
            long minutos = Duration.between(turno.getHoraInicio(), turno.getHoraFin()).toMinutes();
            if (minutos > 0) {
                horas = minutos / 60.0;
            }
        }
        return Math.round(cancha.getPrecioPorHora() * horas * 100.0) / 100.0;
    }

    /** ¿El turno de ese día ya empezó? (no se puede reservar un horario que ya pasó) */
    public boolean turnoYaComenzo(LocalDate fecha, Turnos turno) {
        return fecha.equals(LocalDate.now())
                && turno.getHoraInicio() != null
                && !turno.getHoraInicio().isAfter(LocalTime.now());
    }

    // ---------------------------------------------------------------------

    private Set<String> turnosOcupados(List<Canchas> canchas, LocalDate fecha) {
        Set<String> ocupados = new HashSet<>();
        if (canchas.isEmpty()) {
            return ocupados;
        }
        List<Long> ids = canchas.stream().map(Canchas::getId).toList();
        for (Reservas r : reservaRepo.findByFechaAndCanchaIdIn(fecha, ids)) {
            ocupados.add(r.getCancha().getId() + "-" + r.getTurno().getId());
        }
        return ocupados;
    }

    private List<DisponibilidadDTO> armar(List<Canchas> canchas, List<Turnos> turnos,
                                          LocalDate fecha, Set<String> ocupados) {
        List<DisponibilidadDTO> lista = new ArrayList<>();
        for (Canchas c : canchas) {
            for (Turnos t : turnos) {
                if (ocupados.contains(c.getId() + "-" + t.getId())) continue;
                if (turnoYaComenzo(fecha, t)) continue;
                lista.add(aDTO(c, t, fecha));
            }
        }
        return lista;
    }

    private DisponibilidadDTO aDTO(Canchas c, Turnos t, LocalDate fecha) {
        return new DisponibilidadDTO(
                c.getComplejos().getId(),
                c.getComplejos().getNombre(),
                c.getComplejos().getUbicacion(),
                c.getId(),
                c.getNombre(),
                c.getDeporte() == null ? null : c.getDeporte().name(),
                c.getSuperficie() == null ? null : c.getSuperficie().name(),
                c.getPrecioPorHora(),
                Boolean.TRUE.equals(c.getIluminacion()),
                Boolean.TRUE.equals(c.getTechado()),
                t.getId(),
                t.getHoraInicio(),
                t.getHoraFin(),
                fecha,
                calcularPrecioTotal(c, t));
    }

    private long distanciaMinutos(Turnos a, Turnos b) {
        return distanciaMinutos(a.getHoraInicio(), b.getHoraInicio());
    }

    private long distanciaMinutos(LocalTime a, LocalTime b) {
        return Math.abs(Duration.between(a, b).toMinutes());
    }
}
