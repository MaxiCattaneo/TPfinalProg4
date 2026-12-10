package com.example.TPFINAL.repositorios;

import com.example.TPFINAL.modelos.Canchas;
import com.example.TPFINAL.modelos.Reservas;
import com.example.TPFINAL.modelos.Usuarios;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public interface ReservaRepo extends JpaRepository<Reservas, Long> {
    
    // Busco las reservas de un usuario en particular 
    List<Reservas> findByUsuariosId(Long usuariosId);
    
    // Validacion para saber si la cancha esta disponible
    List<Reservas> findByCanchaAndFechaAndTurnoId(Canchas cancha, LocalDate fecha, Long turnosId);
    
    List<Reservas> findByUsuarios(Usuarios usuario);

    // Para la baja de canchas: ¿tiene reservas de hoy en adelante?
    boolean existsByCanchaIdAndFechaGreaterThanEqual(Long canchaId, LocalDate fecha);

    // Turnos ya tomados de un grupo de canchas en una fecha (búsqueda de disponibilidad)
    List<Reservas> findByFechaAndCanchaIdIn(LocalDate fecha, Collection<Long> canchaIds);

    boolean existsByCodigo(String codigo);

}