package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.station.StationRequestDTO;
import com.aza.stationmanagement.dto.station.StationResponseDTO;
import com.aza.stationmanagement.service.interfaces.StationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stations")
@RequiredArgsConstructor
public class StationController {

    private final StationService stationService;

    @PostMapping
    public ResponseEntity<StationResponseDTO> create(
            @Valid @RequestBody StationRequestDTO requestDTO
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(stationService.create(requestDTO));
    }

    @GetMapping("/{stationId}")
    public ResponseEntity<StationResponseDTO> findById(
            @PathVariable Long stationId
    ) {
        return ResponseEntity.ok(
                stationService.findById(stationId)
        );
    }

    @GetMapping
    public ResponseEntity<List<StationResponseDTO>> findAll() {
        return ResponseEntity.ok(
                stationService.findAll()
        );
    }

    @PutMapping("/{stationId}")
    public ResponseEntity<StationResponseDTO> update(
            @PathVariable Long stationId,
            @Valid @RequestBody StationRequestDTO requestDTO
    ) {
        return ResponseEntity.ok(
                stationService.update(stationId, requestDTO)
        );
    }

    @DeleteMapping("/{stationId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long stationId
    ) {
        stationService.delete(stationId);

        return ResponseEntity.noContent().build();
    }
}
