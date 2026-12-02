package com.fitfactory.repositories;

import com.fitfactory.models.PrediccionNoShow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PrediccionNoShowRepository extends JpaRepository<PrediccionNoShow, Long> {

    Optional<PrediccionNoShow> findFirstByReserva_IdOrderByFechaPrediccionDesc(Long reservaId);

    @Modifying
    @Query("DELETE FROM PrediccionNoShow p WHERE p.reserva.id IN " +
            "(SELECT r.id FROM Reserva r WHERE r.clase.id = :claseId)")
    int deleteByClaseId(@Param("claseId") Long claseId);

    @Query("SELECT p FROM PrediccionNoShow p " +
            "JOIN FETCH p.reserva r " +
            "WHERE r.clase.id = :claseId " +
            "AND r.estado = 'CONFIRMADA' " +
            "AND p.id = (SELECT MAX(p2.id) FROM PrediccionNoShow p2 WHERE p2.reserva = r)")
    List<PrediccionNoShow> findLatestByClaseIdForConfirmedReservations(@Param("claseId") Long claseId);
}
