package com.example.TPFINAL.excepciones;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ValidacionException.class)
    public ResponseEntity<Map<String, Object>> validacion(ValidacionException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("message", ex.getMessage());
        body.put("errors", ex.getErrores());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(ConflictoException.class)
    public ResponseEntity<Map<String, Object>> conflicto(ConflictoException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("message", ex.getMessage());
        if (ex.getCampo() != null) {
            body.put("errors", Map.of(ex.getCampo(), ex.getMessage()));
        }
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(NoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> noEncontrado(NoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", ex.getMessage()));
    }

    // El turno ya no está disponible: 409 con alternativas (mismo complejo, horario siguiente)
    @ExceptionHandler(TurnoNoDisponibleException.class)
    public ResponseEntity<Map<String, Object>> turnoNoDisponible(TurnoNoDisponibleException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("message", ex.getMessage());
        body.put("alternativas", ex.getAlternativas());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    // La pasarela rechazó el pago: 402
    @ExceptionHandler(PagoRechazadoException.class)
    public ResponseEntity<Map<String, Object>> pagoRechazado(PagoRechazadoException ex) {
        return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(Map.of("message", ex.getMessage()));
    }

    // JSON mal formado, por ejemplo letras en un campo numérico o una fecha inválida
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> jsonInvalido(HttpMessageNotReadableException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("message", "Datos con formato inválido");
        String detalle = String.valueOf(ex.getMessage());
        if (detalle.contains("precioPorHora")) {
            body.put("errors", Map.of("precioPorHora", "El precio debe ser un valor numérico positivo"));
        } else if (detalle.contains("fecha")) {
            body.put("errors", Map.of("fecha", "La fecha no tiene un formato válido"));
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }
}
