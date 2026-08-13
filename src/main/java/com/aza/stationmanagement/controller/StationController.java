package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.station.StationCreateDTO;
import com.aza.stationmanagement.dto.station.StationResponseDTO;
import com.aza.stationmanagement.dto.station.StationUpdateDTO;
import com.aza.stationmanagement.service.interfaces.StationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stations")
@RequiredArgsConstructor
public class StationController {

    private final StationService stationService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StationResponseDTO> create(@Valid @RequestBody StationCreateDTO requestDTO) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(stationService.create(requestDTO));
    }

    @GetMapping("/{stationId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR', 'CASHIER')")
    public ResponseEntity<StationResponseDTO> findById(@PathVariable Long stationId) {
        return ResponseEntity.ok(stationService.findById(stationId)
        );
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<StationResponseDTO>> findAll() {
        return ResponseEntity.ok(stationService.findAll()
        );
    }

    @PutMapping("/{stationId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StationResponseDTO> update(
            @PathVariable Long stationId,
            @Valid @RequestBody StationUpdateDTO requestDTO
    ) {
        return ResponseEntity.ok(
                stationService.update(stationId, requestDTO)
        );
    }

    @DeleteMapping("/{stationId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable Long stationId
    ) {
        stationService.delete(stationId);

        return ResponseEntity.noContent().build();
    }
}
