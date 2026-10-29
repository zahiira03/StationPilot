package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.sale.SaleCheckoutDTO;
import com.aza.stationmanagement.dto.sale.SaleCreateDTO;
import com.aza.stationmanagement.dto.sale.SaleResponseDTO;
import com.aza.stationmanagement.entities.enums.SaleType;
import com.aza.stationmanagement.service.interfaces.SaleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sales")
@RequiredArgsConstructor
public class SaleController {

    private final SaleService saleService;

    @PostMapping
    @PreAuthorize("hasRole('CASHIER')")
    public ResponseEntity<SaleResponseDTO> create(@Valid @RequestBody SaleCreateDTO requestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(saleService.create(requestDTO));
    }

    @PostMapping("/{saleId}/checkout")
    @PreAuthorize("hasRole('CASHIER')")
    public ResponseEntity<SaleResponseDTO> checkout(
            @PathVariable Long saleId,
            @Valid @RequestBody SaleCheckoutDTO requestDTO
    ) {
        return ResponseEntity.ok(saleService.checkout(saleId, requestDTO));
    }

    @PatchMapping("/{saleId}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'CASHIER')")
    public ResponseEntity<SaleResponseDTO> cancel(@PathVariable Long saleId) {
        return ResponseEntity.ok(saleService.cancel(saleId));
    }

    @GetMapping("/{saleId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CASHIER')")
    public ResponseEntity<SaleResponseDTO> findById(@PathVariable Long saleId) {
        return ResponseEntity.ok(saleService.findById(saleId));
    }

    @GetMapping("/session/{sessionId}")
    @PreAuthorize("hasRole('CASHIER')")
    public ResponseEntity<Page<SaleResponseDTO>> findPaidBySession(
            @PathVariable Long sessionId, Pageable pageable,
            @RequestParam(required = false) SaleType saleType) {
        return ResponseEntity.ok(saleService.findPaidBySession(sessionId, pageable, saleType));
    }

    @GetMapping("/station/{stationId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<SaleResponseDTO>> findAllByStation(
            @PathVariable Long stationId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(saleService.findAllByStation(stationId, pageable));
    }
}
