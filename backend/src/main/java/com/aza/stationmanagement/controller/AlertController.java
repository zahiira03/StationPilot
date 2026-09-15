package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.alert.AlertResolutionDTO;
import com.aza.stationmanagement.dto.alert.AlertResponseDTO;
import com.aza.stationmanagement.dto.alert.AlertInvestigationDTO;
import com.aza.stationmanagement.service.interfaces.AlertService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {
    private final AlertService alertService;

    @GetMapping("/stations/{stationId}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','CASHIER')")
    public ResponseEntity<Page<AlertResponseDTO>> byStation(
            @PathVariable Long stationId, Pageable pageable) {
        return ResponseEntity.ok(alertService.findAllByStation(stationId, pageable));
    }

    @GetMapping("/tanks/{tankId}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<Page<AlertResponseDTO>> byTank(
            @PathVariable Long tankId, Pageable pageable) {
        return ResponseEntity.ok(alertService.findAllByTank(tankId, pageable));
    }

    @PatchMapping("/{alertId}/acknowledge")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<AlertResponseDTO> acknowledge(@PathVariable Long alertId) {
        return ResponseEntity.ok(alertService.acknowledge(alertId));
    }

    @PatchMapping("/{alertId}/investigation")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<AlertResponseDTO> investigate(
            @PathVariable Long alertId, @Valid @RequestBody AlertInvestigationDTO dto) {
        return ResponseEntity.ok(alertService.addInvestigation(alertId, dto.getNote()));
    }

    @PatchMapping("/{alertId}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<AlertResponseDTO> resolve(
            @PathVariable Long alertId, @Valid @RequestBody AlertResolutionDTO dto) {
        return ResponseEntity.ok(alertService.resolve(alertId, dto.getComment()));
    }
}
