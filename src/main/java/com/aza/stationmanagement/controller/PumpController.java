package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.pump.*;
import com.aza.stationmanagement.service.interfaces.PumpService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PumpController {

    private final PumpService pumpService;


    @PostMapping("/stations/{stationId}/pumps")
    public ResponseEntity<PumpResponseDTO> create(
            @PathVariable Long stationId,
            @Valid @RequestBody PumpRequestDTO requestDTO
    ) {
        PumpResponseDTO response = pumpService.create(stationId,requestDTO);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    @GetMapping("/pumps/{pumpId}")
    public ResponseEntity<PumpResponseDTO> findById(
            @PathVariable Long id
    ) {
        PumpResponseDTO response = pumpService.findById(id);

        return ResponseEntity.ok(response);
    }




    @GetMapping("/stations/{stationId}/pumps")
    public ResponseEntity<List<IslandPumpsResponseDTO>> findAllByStation(
            @PathVariable Long stationId
    ) {
        return ResponseEntity.ok(
                pumpService.findAllByStationGroupedByIsland(stationId)
        );
    }

    @PutMapping("/pumps/{pumpId}")
    public ResponseEntity<PumpResponseDTO> update(
            @PathVariable Long pumpId,
            @Valid @RequestBody PumpRequestDTO requestDTO
    ) {
        PumpResponseDTO response =
                pumpService.update(pumpId, requestDTO);

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/pumps/{pumpId}/status")
    public ResponseEntity<PumpSummaryResponseDTO> changeStatus(
            @PathVariable Long pumpId,
            @Valid @RequestBody PumpStatusRequestDTO pumpStatusRequestDTO
    ) {
        return ResponseEntity.ok(
                pumpService.changeStatus(pumpId, pumpStatusRequestDTO)
        );
    }

    @DeleteMapping("/pumps/{pumpId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long pumpId
    ) {
        pumpService.delete(pumpId);

        return ResponseEntity.noContent().build();
    }
}