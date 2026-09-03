package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.stockmovement.StockMovementResponseDTO;
import com.aza.stationmanagement.dto.tank.*;
import com.aza.stationmanagement.service.interfaces.TankService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tanks")
@RequiredArgsConstructor
public class TankController {
    private final TankService tankService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TankResponseDTO> create(@Valid @RequestBody TankCreateDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tankService.create(dto));
    }

    @GetMapping("/{tankId}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','CASHIER')")
    public ResponseEntity<TankResponseDTO> findById(@PathVariable Long tankId) {
        return ResponseEntity.ok(tankService.findById(tankId));
    }

    @GetMapping("/stations/{stationId}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','CASHIER')")
    public ResponseEntity<List<TankResponseDTO>> findAll(@PathVariable Long stationId) {
        return ResponseEntity.ok(tankService.findAllByStation(stationId));
    }

    @PutMapping("/{tankId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TankResponseDTO> update(@PathVariable Long tankId, @Valid @RequestBody TankUpdateDTO dto) {
        return ResponseEntity.ok(tankService.update(tankId, dto));
    }

    @PatchMapping("/{tankId}/status")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<TankResponseDTO> status(@PathVariable Long tankId, @Valid @RequestBody TankStatusRequestDTO dto) {
        return ResponseEntity.ok(tankService.changeStatus(tankId, dto.getOperationalStatus()));
    }

    @PostMapping("/{tankId}/stock-operations")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<StockMovementResponseDTO> operation(@PathVariable Long tankId, @Valid @RequestBody TankStockOperationDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tankService.recordStockOperation(tankId, dto));
    }

    @PostMapping("/transfers")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<List<StockMovementResponseDTO>> transfer(@Valid @RequestBody TankTransferDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tankService.transfer(dto));
    }

    @DeleteMapping("/{tankId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long tankId) {
        tankService.delete(tankId);
        return ResponseEntity.noContent().build();
    }
}
