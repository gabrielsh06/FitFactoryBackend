package com.fitfactory.repositories;

import com.fitfactory.models.PrediccionNoShow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PrediccionNoShowRepository extends JpaRepository<PrediccionNoShow, Long> {

    Optional<PrediccionNoShow> findFirstByReserva_IdOrderByFechaPrediccionDesc(Long reservaId);
}
