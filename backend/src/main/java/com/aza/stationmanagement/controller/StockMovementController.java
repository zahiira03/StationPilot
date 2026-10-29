package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.stockmovement.StockMovementResponseDTO;
import com.aza.stationmanagement.service.interfaces.StockMovementService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stock-movements")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class StockMovementController {

    private final StockMovementService stockMovementService;

    @GetMapping("/station/{stationId}")
    public ResponseEntity<Page<StockMovementResponseDTO>> findAllByStation(
            @PathVariable Long stationId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(stockMovementService.findAllByStation(stationId, pageable));
    }

    @GetMapping("/shop-item/{shopItemId}")
    public ResponseEntity<Page<StockMovementResponseDTO>> findAllByShopItem(
            @PathVariable Long shopItemId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(stockMovementService.findAllByShopItem(shopItemId, pageable));
    }

    @GetMapping("/tank/{tankId}")
    public ResponseEntity<Page<StockMovementResponseDTO>> findAllByTank(
            @PathVariable Long tankId, Pageable pageable) {
        return ResponseEntity.ok(stockMovementService.findAllByTank(tankId, pageable));
    }
}
