package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    Page<StockMovement> findAllByShopItemIdOrderByCreatedAtDesc(Long shopItemId, Pageable pageable);

    Page<StockMovement> findAllByStationIdOrderByCreatedAtDesc(Long stationId, Pageable pageable);
}
