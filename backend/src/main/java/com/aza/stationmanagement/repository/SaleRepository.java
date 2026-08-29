package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Sale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SaleRepository extends JpaRepository<Sale, Long> {

    boolean existsByCashierId(Long cashierId);

    Optional<Sale> findByIdAndStationId(Long saleId, Long stationId);

    Page<Sale> findAllByStationIdOrderByCreatedAtDesc(Long stationId, Pageable pageable);

    Page<Sale> findAllByCashRegisterSessionIdOrderByCreatedAtDesc(Long sessionId, Pageable pageable);
}
