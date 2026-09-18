package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.CashRegisterSession;
import com.aza.stationmanagement.entities.enums.CashRegisterSessionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CashRegisterSessionRepository extends JpaRepository<CashRegisterSession, Long> {

    boolean existsByReference(String reference);

    Optional<CashRegisterSession> findByIdAndStationId(Long sessionId, Long stationId);

    Optional<CashRegisterSession> findFirstByCashierIdAndStatusOrderByOpenedAtDesc(
            Long cashierId,
            CashRegisterSessionStatus status
    );

    boolean existsByCashierIdAndStatus(Long cashierId, CashRegisterSessionStatus status);

    Page<CashRegisterSession> findAllByStationIdOrderByOpenedAtDesc(Long stationId, Pageable pageable);

    Page<CashRegisterSession> findAllByCashierIdAndStationIdOrderByOpenedAtDescIdDesc(
            Long cashierId, Long stationId, Pageable pageable);
}
