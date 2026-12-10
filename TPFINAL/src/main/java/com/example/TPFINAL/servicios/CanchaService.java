package com.example.TPFINAL.servicios;

import com.example.TPFINAL.dto.CanchaDTO;
import com.example.TPFINAL.excepciones.ConflictoException;
import com.example.TPFINAL.excepciones.NoEncontradoException;
import com.example.TPFINAL.excepciones.ValidacionException;
import com.example.TPFINAL.modelos.Canchas;
import com.example.TPFINAL.modelos.Complejos;
import com.example.TPFINAL.repositorios.CanchaRepo;
import com.example.TPFINAL.repositorios.ComplejoRepo;
import com.example.TPFINAL.repositorios.ReservaRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CanchaService {
    @Autowired
    private CanchaRepo canchaRepo;

    @Autowired
    private ComplejoRepo complejoRepo;

    @Autowired
    private ReservaRepo reservaRepo;

    public List<Canchas> CanchasPorComplejo(Long complejosId) {
        return canchaRepo.findByComplejosId(complejosId);
    }

    public List<Canchas> CanchasDisponibles(Long complejosId, LocalDate fecha, Long turnoId) {
        return canchaRepo.findCanchasDisponibles(complejosId, fecha, turnoId);
    }

    // ---------------------------------------------------------------------
    // ABM de canchas (CU1 - Gestionar canchas del complejo)
    // ---------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<CanchaDTO> listarActivasPorComplejo(Long complejoId) {
        if (!complejoRepo.existsById(complejoId)) {
            throw new NoEncontradoException("El complejo no existe");
        }
        return canchaRepo.findActivasByComplejo(complejoId, Canchas.Estado.INACTIVO)
                .stream().map(this::aDTO).toList();
    }

    @Transactional(readOnly = true)
    public CanchaDTO obtener(Long id) {
        return aDTO(buscarActiva(id));
    }

    // ALTA
    @Transactional
    public CanchaDTO crear(Long complejoId, CanchaDTO dto) {
        Complejos complejo = complejoRepo.findById(complejoId)
                .orElseThrow(() -> new NoEncontradoException("El complejo no existe"));

        Canchas cancha = new Canchas();
        cancha.setComplejos(complejo);
        cancha.setEstado(Canchas.Estado.ACTIVO);   // paso 4 del alta: queda Activa
        aplicarDatos(cancha, dto, -1L);
        return aDTO(canchaRepo.save(cancha));
    }

    // MODIFICACIÓN (el precio nuevo solo afecta a reservas futuras: las reservas no guardan precio)
    @Transactional
    public CanchaDTO modificar(Long id, CanchaDTO dto) {
        Canchas cancha = buscarActiva(id);
        aplicarDatos(cancha, dto, id);
        return aDTO(canchaRepo.save(cancha));
    }

    // BAJA (lógica): pasa a INACTIVA; se rechaza si tiene reservas de hoy en adelante
    @Transactional
    public void eliminar(Long id) {
        Canchas cancha = buscarActiva(id);
        if (reservaRepo.existsByCanchaIdAndFechaGreaterThanEqual(id, LocalDate.now())) {
            throw new ConflictoException("No se puede eliminar la cancha porque posee turnos reservados pendientes");
        }
        cancha.setEstado(Canchas.Estado.INACTIVO);
        canchaRepo.save(cancha);
    }

    // ---------------------------------------------------------------------

    private Canchas buscarActiva(Long id) {
        Canchas cancha = canchaRepo.findById(id)
                .orElseThrow(() -> new NoEncontradoException("La cancha no existe"));
        if (cancha.getEstado() == Canchas.Estado.INACTIVO) {
            throw new NoEncontradoException("La cancha no existe");
        }
        return cancha;
    }

    /** Valida los datos y los copia a la entidad. Lanza ValidacionException o ConflictoException. */
    private void aplicarDatos(Canchas cancha, CanchaDTO dto, Long excluirId) {
        Map<String, String> errores = new LinkedHashMap<>();

        Canchas.Deporte deporte = null;
        if (dto.deporte() == null || dto.deporte().isBlank()) {
            errores.put("deporte", "El campo Deporte es obligatorio");
        } else {
            try {
                deporte = Canchas.Deporte.valueOf(dto.deporte());
            } catch (IllegalArgumentException e) {
                errores.put("deporte", "El Deporte seleccionado no es válido");
            }
        }

        String nombre = dto.nombre() == null ? "" : dto.nombre().trim();
        if (nombre.isEmpty()) {
            errores.put("nombre", "El campo Nombre es obligatorio");
        }

        Canchas.Superficie superficie = null;
        if (dto.superficie() == null || dto.superficie().isBlank()) {
            errores.put("superficie", "El campo Superficie es obligatorio");
        } else {
            try {
                superficie = Canchas.Superficie.valueOf(dto.superficie());
            } catch (IllegalArgumentException e) {
                errores.put("superficie", "La Superficie seleccionada no es válida");
            }
        }

        if (dto.precioPorHora() == null) {
            errores.put("precioPorHora", "El campo Precio es obligatorio");
        } else if (dto.precioPorHora().isNaN() || dto.precioPorHora().isInfinite() || dto.precioPorHora() <= 0) {
            errores.put("precioPorHora", "El precio debe ser un valor numérico positivo");
        }

        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }

        Long complejoId = cancha.getComplejos().getId();
        if (canchaRepo.existeNombreActivo(complejoId, nombre, excluirId, Canchas.Estado.INACTIVO)) {
            throw new ConflictoException("nombre",
                    "Ya existe una cancha con este identificador en el complejo. Por favor, asigne uno distinto");
        }

        cancha.setDeporte(deporte);
        cancha.setNombre(nombre);
        cancha.setSuperficie(superficie);
        cancha.setPrecioPorHora(dto.precioPorHora());
        cancha.setIluminacion(Boolean.TRUE.equals(dto.iluminacion()));
        cancha.setTechado(Boolean.TRUE.equals(dto.techado()));
    }

    private CanchaDTO aDTO(Canchas c) {
        return new CanchaDTO(
                c.getId(),
                c.getDeporte() == null ? null : c.getDeporte().name(),
                c.getNombre(),
                c.getSuperficie() == null ? null : c.getSuperficie().name(),
                c.getPrecioPorHora(),
                Boolean.TRUE.equals(c.getIluminacion()),
                Boolean.TRUE.equals(c.getTechado()),
                c.getEstado() == null ? Canchas.Estado.ACTIVO.name() : c.getEstado().name(),
                c.getComplejos() == null ? null : c.getComplejos().getId());
    }
}
