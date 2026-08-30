package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.shopitem.ShopItemCreateDTO;
import com.aza.stationmanagement.dto.shopitem.ShopItemResponseDTO;
import com.aza.stationmanagement.dto.shopitem.ShopItemUpdateDTO;
import com.aza.stationmanagement.dto.shopitem.StockAdjustmentDTO;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.ShopItem;
import com.aza.stationmanagement.entities.Station;
import com.aza.stationmanagement.entities.StockMovement;
import com.aza.stationmanagement.entities.enums.StockMovementType;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.InsufficientStockException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.ShopItemMapper;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.repository.ShopItemRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.repository.StockMovementRepository;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.interfaces.ShopItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;

import static com.aza.stationmanagement.utils.StringNormalizer.normalizeIdentifier;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShopItemServiceImpl implements ShopItemService {

    private static final EnumSet<StockMovementType> MANUAL_TYPES = EnumSet.of(
            StockMovementType.PURCHASE,
            StockMovementType.MANUAL_ADJUSTMENT,
            StockMovementType.LOSS,
            StockMovementType.DAMAGE
    );

    private final ShopItemRepository shopItemRepository;
    private final StationRepository stationRepository;
    private final AppUserRepository appUserRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ShopItemMapper shopItemMapper;
    private final CurrentUserService currentUserService;

    @Override
    @Transactional
    public ShopItemResponseDTO create(ShopItemCreateDTO requestDTO) {
        Station station = findAccessibleStation(requestDTO.getStationId());
        String code = normalizeIdentifier(requestDTO.getCode());
        if (shopItemRepository.existsByStationIdAndCodeIgnoreCase(station.getId(), code)) {
            throw new ResourceAlreadyExistsException("An item with code " + code + " already exists in this station");
        }

        LocalDateTime now = LocalDateTime.now();
        ShopItem item = shopItemMapper.toEntity(requestDTO);
        item.setCode(code);
        item.setName(requestDTO.getName().trim());
        item.setStation(station);
        item.setCreatedAt(now);
        item.setUpdatedAt(now);
        ShopItem saved = shopItemRepository.save(item);

        recordMovement(saved, currentUser(), StockMovementType.INITIAL_STOCK,
                saved.getStock(), 0, saved.getStock(), "ITEM-CREATION", "Initial stock");
        return shopItemMapper.toResponseDTO(saved);
    }

    @Override
    public ShopItemResponseDTO findById(Long shopItemId) {
        ShopItem item = findAccessibleItem(shopItemId);
        return shopItemMapper.toResponseDTO(item);
    }

    @Override
    public Page<ShopItemResponseDTO> findAllByStation(Long stationId, Pageable pageable) {
        findAccessibleStation(stationId);
        return shopItemRepository.findAllByStationIdOrderByNameAsc(stationId, pageable)
                .map(shopItemMapper::toResponseDTO);
    }

    @Override
    public Page<ShopItemResponseDTO> findLowStockByStation(Long stationId, Pageable pageable) {
        findAccessibleStation(stationId);
        return shopItemRepository.findLowStockItems(stationId, pageable)
                .map(shopItemMapper::toResponseDTO);
    }

    @Override
    @Transactional
    public ShopItemResponseDTO update(Long shopItemId, ShopItemUpdateDTO requestDTO) {
        ShopItem item = findAccessibleItem(shopItemId);
        String code = normalizeIdentifier(requestDTO.getCode());
        if (shopItemRepository.existsByStationIdAndCodeIgnoreCaseAndIdNot(
                item.getStation().getId(), code, shopItemId)) {
            throw new ResourceAlreadyExistsException("Another item with code " + code + " already exists");
        }

        shopItemMapper.updateEntity(requestDTO, item);
        item.setCode(code);
        item.setName(requestDTO.getName().trim());
        item.setUpdatedAt(LocalDateTime.now());
        return shopItemMapper.toResponseDTO(shopItemRepository.save(item));
    }

    @Override
    @Transactional
    public ShopItemResponseDTO adjustStock(Long shopItemId, StockAdjustmentDTO requestDTO) {
        ShopItem current = findAccessibleItem(shopItemId);
        ShopItem item = shopItemRepository.findByIdAndStationIdForUpdate(
                        shopItemId, current.getStation().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Shop item not found with id: " + shopItemId));

        validateAdjustment(requestDTO);
        int before = item.getStock();
        int after;
        try {
            after = Math.addExact(before, requestDTO.getQuantityChange());
        } catch (ArithmeticException ex) {
            throw new BusinessRuleException("Stock adjustment is outside the supported range");
        }
        if (after < 0) {
            throw new InsufficientStockException("Stock cannot become negative for item " + item.getCode());
        }

        item.setStock(after);
        item.setUpdatedAt(LocalDateTime.now());
        shopItemRepository.save(item);
        recordMovement(item, currentUser(), requestDTO.getMovementType(), requestDTO.getQuantityChange(),
                before, after, trim(requestDTO.getReference()), requestDTO.getReason().trim());
        return shopItemMapper.toResponseDTO(item);
    }

    private void validateAdjustment(StockAdjustmentDTO requestDTO) {
        StockMovementType type = requestDTO.getMovementType();
        int quantity = requestDTO.getQuantityChange();
        if (!MANUAL_TYPES.contains(type)) {
            throw new BusinessRuleException("Movement type " + type + " cannot be created manually");
        }
        if (quantity == 0) {
            throw new BusinessRuleException("Stock adjustment quantity must not be zero");
        }
        if (type == StockMovementType.PURCHASE && quantity < 0) {
            throw new BusinessRuleException("A purchase must increase stock");
        }
        if ((type == StockMovementType.LOSS || type == StockMovementType.DAMAGE) && quantity > 0) {
            throw new BusinessRuleException(type + " must decrease stock");
        }
    }

    private ShopItem findAccessibleItem(Long shopItemId) {
        ShopItem item = shopItemRepository.findById(shopItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop item not found with id: " + shopItemId));
        currentUserService.requireSameStation(item.getStation().getId());
        return item;
    }

    private Station findAccessibleStation(Long stationId) {
        Station station = stationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Station not found with id: " + stationId));
        currentUserService.requireSameStation(stationId);
        return station;
    }

    private AppUser currentUser() {
        return appUserRepository.findById(currentUserService.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user was not found"));
    }

    private void recordMovement(ShopItem item, AppUser user, StockMovementType type, int quantity,
                                int before, int after, String reference, String reason) {
        StockMovement movement = new StockMovement();
        movement.setShopItem(item);
        movement.setStation(item.getStation());
        movement.setPerformedBy(user);
        movement.setMovementType(type);
        movement.setQuantity(quantity);
        movement.setStockBefore(before);
        movement.setStockAfter(after);
        movement.setReference(reference);
        movement.setReason(reason);
        movement.setCreatedAt(LocalDateTime.now());
        stockMovementRepository.save(movement);
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
