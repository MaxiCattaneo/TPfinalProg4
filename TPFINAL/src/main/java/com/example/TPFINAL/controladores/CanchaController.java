package com.example.TPFINAL.controladores;

import com.example.TPFINAL.dto.CanchaDTO;
import com.example.TPFINAL.servicios.CanchaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** ABM de canchas por complejo. Consultar: cualquier usuario autenticado. Alta/baja/modificación: ADMIN. */
@RestController
@RequestMapping("/api")
public class CanchaController {

    @Autowired
    private CanchaService canchaService;

    @GetMapping("/complejos/{complejoId}/canchas")
    public List<CanchaDTO> listar(@PathVariable Long complejoId) {
        return canchaService.listarActivasPorComplejo(complejoId);
    }

    @GetMapping("/canchas/{id}")
    public CanchaDTO obtener(@PathVariable Long id) {
        return canchaService.obtener(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/complejos/{complejoId}/canchas")
    public ResponseEntity<CanchaDTO> crear(@PathVariable Long complejoId, @RequestBody CanchaDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(canchaService.crear(complejoId, dto));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/canchas/{id}")
    public CanchaDTO modificar(@PathVariable Long id, @RequestBody CanchaDTO dto) {
        return canchaService.modificar(id, dto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/canchas/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        canchaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
