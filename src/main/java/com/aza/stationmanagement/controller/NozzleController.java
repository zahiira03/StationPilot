package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.nozzle.NozzleRequestDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleResponseDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleStatusRequestDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleSummaryResponseDTO;
import com.aza.stationmanagement.service.interfaces.NozzleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class NozzleController {

    private final NozzleService nozzleService;

    // Create a nozzle inside a specific pump
    @PostMapping("/pumps/{pumpId}/nozzles")
    public ResponseEntity<NozzleResponseDTO> create(
            @PathVariable Long pumpId,
            @Valid @RequestBody NozzleRequestDTO requestDTO
    ) {
        NozzleResponseDTO response =
                nozzleService.create(pumpId, requestDTO);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Find nozzle by id
    @GetMapping("/nozzles/{id}")
    public ResponseEntity<NozzleResponseDTO> findById(@PathVariable Long id) {
        NozzleResponseDTO response = nozzleService.findById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/pumps/{pumpId}/nozzles")
    public ResponseEntity<List<NozzleSummaryResponseDTO>> findAllByPump(
            @PathVariable Long pumpId
    ) {
        return ResponseEntity.ok(
                nozzleService.findAllByPump(pumpId)
        );
    }

    @PutMapping("/nozzles/{nozzleId}")
    public ResponseEntity<NozzleResponseDTO> update(
            @PathVariable Long nozzleId,
            @Valid @RequestBody NozzleRequestDTO requestDTO
    ) {
        return ResponseEntity.ok(
                nozzleService.update(nozzleId, requestDTO)
        );
    }

    @PatchMapping("/nozzles/{nozzleId}/status")
    public ResponseEntity<NozzleResponseDTO> changeStatus(
            @PathVariable Long nozzleId,
            @Valid @RequestBody NozzleStatusRequestDTO requestDTO
    ) {
        return ResponseEntity.ok(
                nozzleService.changeStatus(nozzleId, requestDTO)
        );
    }

    @DeleteMapping("/nozzles/{nozzleId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long nozzleId
    ) {
        nozzleService.delete(nozzleId);

        return ResponseEntity.noContent().build();
    }
}