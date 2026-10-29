package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.tankmeasure.TankMeasureCreateDTO;
import com.aza.stationmanagement.dto.tankmeasure.TankMeasureResponseDTO;
import com.aza.stationmanagement.dto.tankmeasure.TankMeasureInvalidationDTO;
import com.aza.stationmanagement.service.interfaces.TankMeasureService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tanks/{tankId}/measures")
@RequiredArgsConstructor
public class TankMeasureController {
    private final TankMeasureService tankMeasureService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<TankMeasureResponseDTO> create(
            @PathVariable Long tankId, @Valid @RequestBody TankMeasureCreateDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tankMeasureService.create(tankId, dto));
    }

    @GetMapping("/latest")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<TankMeasureResponseDTO> latest(@PathVariable Long tankId) {
        return ResponseEntity.ok(tankMeasureService.findLatest(tankId));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<Page<TankMeasureResponseDTO>> history(
            @PathVariable Long tankId, Pageable pageable) {
        return ResponseEntity.ok(tankMeasureService.findHistory(tankId, pageable));
    }

    @PatchMapping("/{measureId}/invalidate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TankMeasureResponseDTO> invalidate(
            @PathVariable Long tankId, @PathVariable Long measureId,
            @Valid @RequestBody TankMeasureInvalidationDTO dto) {
        return ResponseEntity.ok(tankMeasureService.invalidate(tankId, measureId, dto.getReason()));
    }
}
