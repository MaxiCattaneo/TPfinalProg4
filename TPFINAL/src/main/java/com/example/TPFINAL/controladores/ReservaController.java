package com.example.TPFINAL.controladores;

import com.example.TPFINAL.dto.ReservasDTO;
import com.example.TPFINAL.dto.TomarReservasDTO;
import com.example.TPFINAL.modelos.Reservas;
import com.example.TPFINAL.servicios.ReservaService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/reservas")
@CrossOrigin(origins = "http://localhost:4200")
public class ReservaController {

    private final ReservaService reservaService;

    @Autowired
    public ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<ReservasDTO>> obtenerTodas() {
        List<ReservasDTO> reservas = reservaService.TodasLasReservas()
                .stream()
                .map(reservaService::convertirAReservaDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(reservas);
    }

    @GetMapping("/{id}")
    public ResponseEntity<List<ReservasDTO>> obtenerPorId(@PathVariable Long id) {
        List<ReservasDTO> reservas = reservaService.ReservasPorUsuario(id)
                .stream()
                .map(reservaService::convertirAReservaDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(reservas);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarReserva(@PathVariable Long id) {
        reservaService.cancelarReserva(id);
        return ResponseEntity.noContent().build();
    }
    
    @PostMapping("/reservar")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<ReservasDTO> reservarCancha(@RequestBody TomarReservasDTO dto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();

        // Errores: 400 datos inválidos, 402 pago rechazado, 404 no existe, 409 turno ya no disponible
        Reservas nuevaReserva = reservaService.crearReserva(dto, username);
        return ResponseEntity.status(HttpStatus.CREATED).body(reservaService.convertirAReservaDTO(nuevaReserva));
    }

    @GetMapping("/mias")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<List<ReservasDTO>> obtenerMisReservas() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName(); // el email o nombre de usuario que esté en el token

        List<ReservasDTO> reservas = reservaService
            .obtenerReservasPorUsername(username)
            .stream()
            .map(reservaService::convertirAReservaDTO)
            .collect(Collectors.toList());

        return ResponseEntity.ok(reservas);
    }
    @GetMapping("/consultarReserva/{id}")
    public ResponseEntity<ReservasDTO> obtenerReservaPorId(@PathVariable Long id) {
        Reservas reserva = reservaService.buscarReservaPorId(id);
        if (reserva == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(reservaService.convertirAReservaDTO(reserva));
    }
}
