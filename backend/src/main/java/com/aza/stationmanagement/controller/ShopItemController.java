package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.shopitem.ShopItemCreateDTO;
import com.aza.stationmanagement.dto.shopitem.ShopItemResponseDTO;
import com.aza.stationmanagement.dto.shopitem.ShopItemUpdateDTO;
import com.aza.stationmanagement.dto.shopitem.StockAdjustmentDTO;
import com.aza.stationmanagement.service.interfaces.ShopItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/shop-items")
@RequiredArgsConstructor
public class ShopItemController {

    private final ShopItemService shopItemService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ShopItemResponseDTO> create(@Valid @RequestBody ShopItemCreateDTO requestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shopItemService.create(requestDTO));
    }

    @GetMapping("/{shopItemId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CASHIER')")
    public ResponseEntity<ShopItemResponseDTO> findById(@PathVariable Long shopItemId) {
        return ResponseEntity.ok(shopItemService.findById(shopItemId));
    }

    @GetMapping("/station/{stationId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CASHIER')")
    public ResponseEntity<Page<ShopItemResponseDTO>> findAllByStation(
            @PathVariable Long stationId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(shopItemService.findAllByStation(stationId, pageable));
    }

    @GetMapping("/station/{stationId}/low-stock")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<ShopItemResponseDTO>> findLowStock(
            @PathVariable Long stationId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(shopItemService.findLowStockByStation(stationId, pageable));
    }

    @PutMapping("/{shopItemId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ShopItemResponseDTO> update(
            @PathVariable Long shopItemId,
            @Valid @RequestBody ShopItemUpdateDTO requestDTO
    ) {
        return ResponseEntity.ok(shopItemService.update(shopItemId, requestDTO));
    }

    @PatchMapping("/{shopItemId}/stock")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ShopItemResponseDTO> adjustStock(
            @PathVariable Long shopItemId,
            @Valid @RequestBody StockAdjustmentDTO requestDTO
    ) {
        return ResponseEntity.ok(shopItemService.adjustStock(shopItemId, requestDTO));
    }

    @PostMapping(value = "/{shopItemId}/image", consumes = "multipart/form-data")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ShopItemResponseDTO> uploadImage(
            @PathVariable Long shopItemId,
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "altText", required = false) String altText
    ) {
        return ResponseEntity.ok(shopItemService.uploadImage(shopItemId, file, altText));
    }

    @DeleteMapping("/{shopItemId}/image")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ShopItemResponseDTO> deleteImage(@PathVariable Long shopItemId) {
        return ResponseEntity.ok(shopItemService.deleteImage(shopItemId));
    }
}
