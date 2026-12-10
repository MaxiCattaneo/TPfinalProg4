package com.example.TPFINAL.repositorios;

import com.example.TPFINAL.modelos.Canchas;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CanchaRepo extends JpaRepository<Canchas, Long> {
    
    // Ver las canchas por complejos
    List<Canchas> findByComplejosId(Long complejosId);

    // Canchas activas de un complejo (estado null = cargada antes del ABM, cuenta como activa)
    @Query("SELECT c FROM Canchas c WHERE c.complejos.id = :complejoId " +
           "AND (c.estado IS NULL OR c.estado <> :inactivo) ORDER BY c.nombre")
    List<Canchas> findActivasByComplejo(@Param("complejoId") Long complejoId,
                                        @Param("inactivo") Canchas.Estado inactivo);

    // Búsqueda del CU2: canchas activas de un deporte, filtradas por localidad/barrio del complejo.
    // ubicacion = "" no filtra nada.
    @Query("SELECT c FROM Canchas c JOIN FETCH c.complejos co WHERE c.deporte = :deporte " +
           "AND (c.estado IS NULL OR c.estado <> :inactivo) " +
           "AND LOWER(COALESCE(co.ubicacion, '')) LIKE LOWER(CONCAT('%', :ubicacion, '%')) " +
           "ORDER BY co.nombre, c.nombre")
    List<Canchas> buscarActivas(@Param("deporte") Canchas.Deporte deporte,
                                @Param("ubicacion") String ubicacion,
                                @Param("inactivo") Canchas.Estado inactivo);

    // Para detectar un nombre repetido dentro del complejo (ignora mayúsculas y canchas dadas de baja).
    // excluirId: en una modificación se pasa el id de la propia cancha; en un alta, -1.
    @Query("SELECT COUNT(c) > 0 FROM Canchas c WHERE c.complejos.id = :complejoId " +
           "AND LOWER(c.nombre) = LOWER(:nombre) AND c.id <> :excluirId " +
           "AND (c.estado IS NULL OR c.estado <> :inactivo)")
    boolean existeNombreActivo(@Param("complejoId") Long complejoId,
                               @Param("nombre") String nombre,
                               @Param("excluirId") Long excluirId,
                               @Param("inactivo") Canchas.Estado inactivo);
    
    // Query para ver las canchas que tengo disponibles, es decir que no existe su turno en las reservas
    // (y que no fueron dadas de baja)
    @Query("SELECT c FROM Canchas c WHERE c.complejos.id = :complejoId AND " +
           "(c.estado IS NULL OR c.estado <> :inactivo) AND " +
           "NOT EXISTS (SELECT r FROM Reservas r WHERE r.cancha = c AND " +
           "r.fecha = :fecha AND r.turno.id = :turnoId)")
    List<Canchas> findCanchasDisponibles(
        @Param("complejoId") Long complejosId,
        @Param("fecha") LocalDate fecha,
        @Param("turnoId") Long turnoId,
        @Param("inactivo") Canchas.Estado inactivo
    );

    // Misma firma que tenía antes, para no romper a quien ya la llama
    default List<Canchas> findCanchasDisponibles(Long complejosId, LocalDate fecha, Long turnoId) {
        return findCanchasDisponibles(complejosId, fecha, turnoId, Canchas.Estado.INACTIVO);
    }

    Optional<Canchas> findByNombre(String nombre);
}
