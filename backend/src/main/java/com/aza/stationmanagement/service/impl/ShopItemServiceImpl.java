package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.shopitem.ShopItemCreateDTO;
import com.aza.stationmanagement.dto.shopitem.ShopItemResponseDTO;
import com.aza.stationmanagement.dto.shopitem.ShopItemUpdateDTO;
import com.aza.stationmanagement.dto.shopitem.StockAdjustmentDTO;
import com.aza.stationmanagement.dto.storage.StoredProductImage;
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
import com.aza.stationmanagement.service.interfaces.ProductImageStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.EnumSet;

import static com.aza.stationmanagement.utils.StringNormalizer.normalizeIdentifier;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class ShopItemServiceImpl implements ShopItemService {

    private static final EnumSet<StockMovementType> MANUAL_TYPES = EnumSet.of(
            StockMovementType.PURCHASE,
            StockMovementType.MANUAL_ADJUSTMENT,
            StockMovementType.LOSS,
            StockMovementType.DAMAGE
    );

    private final com.aza.stationmanagement.service.ShopCategoryService shopCategoryService;
    private final ShopItemRepository shopItemRepository;
    private final StationRepository stationRepository;
    private final AppUserRepository appUserRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ShopItemMapper shopItemMapper;
    private final CurrentUserService currentUserService;
    private final ProductImageStorageService productImageStorageService;

    @Override
    @Transactional
    public ShopItemResponseDTO create(ShopItemCreateDTO requestDTO) {
        Station station = findAccessibleStation(requestDTO.getStationId());
        shopCategoryService.requireCategory(station.getId(), requestDTO.getCategory());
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

        shopCategoryService.requireCategory(item.getStation().getId(), requestDTO.getCategory());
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

    @Override
    @Transactional
    public ShopItemResponseDTO uploadImage(Long shopItemId, MultipartFile file, String altText) {
        ShopItem item = findAccessibleItem(shopItemId);
        String previousPublicId = item.getImagePublicId();
        StoredProductImage uploadedImage = productImageStorageService.upload(shopItemId, file);

        try {
            item.setImagePublicId(uploadedImage.publicId());
            item.setImageVersion(uploadedImage.version());
            item.setImageSecureUrl(uploadedImage.secureUrl());
            item.setImageAltText(normalizeAltText(altText, item.getName()));
            item.setUpdatedAt(LocalDateTime.now());
            ShopItem saved = shopItemRepository.saveAndFlush(item);

            if (previousPublicId != null && !previousPublicId.isBlank()
                    && !previousPublicId.equals(uploadedImage.publicId())) {
                deleteAfterCommit(previousPublicId);
            }
            return shopItemMapper.toResponseDTO(saved);
        } catch (RuntimeException exception) {
            safelyDelete(uploadedImage.publicId());
            throw exception;
        }
    }

    @Override
    @Transactional
    public ShopItemResponseDTO deleteImage(Long shopItemId) {
        ShopItem item = findAccessibleItem(shopItemId);
        String publicId = item.getImagePublicId();

        if (publicId == null || publicId.isBlank()) {
            return shopItemMapper.toResponseDTO(item);
        }

        item.setImagePublicId(null);
        item.setImageVersion(null);
        item.setImageSecureUrl(null);
        item.setImageAltText(null);
        item.setUpdatedAt(LocalDateTime.now());
        ShopItem saved = shopItemRepository.saveAndFlush(item);
        deleteAfterCommit(publicId);
        return shopItemMapper.toResponseDTO(saved);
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

    private String normalizeAltText(String altText, String productName) {
        String normalized = altText == null ? "" : altText.trim();
        if (normalized.isEmpty()) {
            return "Photo du produit " + productName;
        }
        if (normalized.length() > 255) {
            throw new BusinessRuleException("Le texte alternatif ne doit pas dépasser 255 caractères");
        }
        return normalized;
    }

    private void deleteAfterCommit(String publicId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                safelyDelete(publicId);
            }
        });
    }

    private void safelyDelete(String publicId) {
        try {
            productImageStorageService.delete(publicId);
        } catch (RuntimeException exception) {
            log.warn("Unable to delete product image {} from external storage", publicId, exception);
        }
    }
}
