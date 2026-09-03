package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.stockmovement.StockMovementResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface StockMovementService {
    Page<StockMovementResponseDTO> findAllByStation(Long stationId, Pageable pageable);
    Page<StockMovementResponseDTO> findAllByShopItem(Long shopItemId, Pageable pageable);
    Page<StockMovementResponseDTO> findAllByTank(Long tankId, Pageable pageable);
}
