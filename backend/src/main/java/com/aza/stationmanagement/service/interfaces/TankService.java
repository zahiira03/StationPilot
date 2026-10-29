package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.stockmovement.StockMovementResponseDTO;
import com.aza.stationmanagement.dto.tank.*;
import com.aza.stationmanagement.entities.enums.TankOperationalStatus;
import java.util.List;

public interface TankService {
    TankResponseDTO create(TankCreateDTO dto);
    TankResponseDTO findById(Long id);
    List<TankResponseDTO> findAllByStation(Long stationId);
    TankResponseDTO update(Long id, TankUpdateDTO dto);
    TankResponseDTO changeStatus(Long id, TankOperationalStatus status);
    StockMovementResponseDTO recordStockOperation(Long id, TankStockOperationDTO dto);
    List<StockMovementResponseDTO> transfer(TankTransferDTO dto);
    void delete(Long id);
}
