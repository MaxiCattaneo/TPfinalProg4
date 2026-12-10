package com.example.TPFINAL.controladores;

import com.example.TPFINAL.dto.BusquedaDisponibilidadDTO;
import com.example.TPFINAL.servicios.DisponibilidadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * Buscador de canchas del CU2. Es público (SecurityConfig): se puede buscar sin sesión
 * y recién se pide login al seleccionar un horario.
 */
@RestController
@RequestMapping("/api/disponibilidad")
@CrossOrigin(origins = "http://localhost:4200")
public class DisponibilidadController {

    @Autowired
    private DisponibilidadService disponibilidadService;

    @GetMapping
    public BusquedaDisponibilidadDTO buscar(
            @RequestParam(required = false, defaultValue = "") String ubicacion,
            @RequestParam(required = false) String deporte,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Long turnoId) {
        return disponibilidadService.buscar(ubicacion, deporte, fecha, turnoId);
    }
}
