package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.stockmovement.StockMovementResponseDTO;
import com.aza.stationmanagement.entities.ShopItem;
import com.aza.stationmanagement.entities.Tank;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.StockMovementMapper;
import com.aza.stationmanagement.repository.ShopItemRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.repository.StockMovementRepository;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.interfaces.StockMovementService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockMovementServiceImpl implements StockMovementService {

    private final StockMovementRepository stockMovementRepository;
    private final ShopItemRepository shopItemRepository;
    private final StationRepository stationRepository;
    private final com.aza.stationmanagement.repository.TankRepository tankRepository;
    private final StockMovementMapper stockMovementMapper;
    private final CurrentUserService currentUserService;

    @Override
    public Page<StockMovementResponseDTO> findAllByStation(Long stationId, Pageable pageable) {
        if (!stationRepository.existsById(stationId)) {
            throw new ResourceNotFoundException("Station not found with id: " + stationId);
        }
        currentUserService.requireSameStation(stationId);
        return stockMovementRepository.findAllByStationIdOrderByCreatedAtDesc(stationId, pageable)
                .map(stockMovementMapper::toResponseDTO);
    }

    @Override
    public Page<StockMovementResponseDTO> findAllByShopItem(Long shopItemId, Pageable pageable) {
        ShopItem item = shopItemRepository.findById(shopItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop item not found with id: " + shopItemId));
        currentUserService.requireSameStation(item.getStation().getId());
        return stockMovementRepository.findAllByShopItemIdOrderByCreatedAtDesc(shopItemId, pageable)
                .map(stockMovementMapper::toResponseDTO);
    }

    @Override
    public Page<StockMovementResponseDTO> findAllByTank(Long tankId, Pageable pageable) {
        Tank tank = tankRepository.findById(tankId)
                .orElseThrow(() -> new ResourceNotFoundException("Tank not found with id: " + tankId));
        currentUserService.requireSameStation(tank.getStation().getId());
        return stockMovementRepository.findAllByTankIdOrderByCreatedAtDesc(tankId, pageable)
                .map(stockMovementMapper::toResponseDTO);
    }
}
