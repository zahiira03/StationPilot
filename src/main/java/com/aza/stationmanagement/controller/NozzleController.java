package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.nozzle.NozzleRequestDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleResponseDTO;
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
        NozzleResponseDTO response = nozzleService.create(pumpId, requestDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Find nozzle by id
    @GetMapping("/nozzles/{id}")
    public ResponseEntity<NozzleResponseDTO> findById(@PathVariable Long id) {
        NozzleResponseDTO response = nozzleService.findById(id);
        return ResponseEntity.ok(response);
    }

    // Find all nozzles of a specific pump
    @GetMapping("/pumps/{pumpId}/nozzles")
    public ResponseEntity<List<NozzleResponseDTO>> findAllByPumpId(
            @PathVariable Long pumpId
    ) {
        List<NozzleResponseDTO> response = nozzleService.findAllByPumpId(pumpId);
        return ResponseEntity.ok(response);
    }
}