package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.nozzle.*;
import com.aza.stationmanagement.service.interfaces.NozzleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/nozzles")
@RequiredArgsConstructor
public class NozzleController {

    private final NozzleService nozzleService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<NozzleResponseDTO> create(@Valid @RequestBody NozzleCreateDTO requestDTO) {

        NozzleResponseDTO response = nozzleService.create(requestDTO);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{nozzleId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR', 'CASHIER')")
    public ResponseEntity<NozzleResponseDTO> findById(@PathVariable Long nozzleId) {

        NozzleResponseDTO response = nozzleService.findById(nozzleId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/pumps/{pumpId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR', 'CASHIER')")
    public ResponseEntity<List<NozzleSummaryResponseDTO>> findAllByPump(
            @PathVariable Long pumpId) {

        List<NozzleSummaryResponseDTO> response =
                nozzleService.findAllByPump(pumpId);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{nozzleId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<NozzleResponseDTO> update(
            @PathVariable Long nozzleId,
            @Valid @RequestBody NozzleUpdateDTO requestDTO) {

        NozzleResponseDTO response = nozzleService.update(nozzleId, requestDTO);

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{nozzleId}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseEntity<NozzleResponseDTO> changeStatus(
            @PathVariable Long nozzleId,
            @Valid @RequestBody NozzleStatusRequestDTO requestDTO) {

        NozzleResponseDTO response =
                nozzleService.changeStatus(nozzleId, requestDTO.getNozzleStatus());

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{nozzleId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable Long nozzleId) {

        nozzleService.delete(nozzleId);

        return ResponseEntity.noContent().build();
    }
}
