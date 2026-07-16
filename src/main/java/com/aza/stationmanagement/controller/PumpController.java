package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.pump.PumpRequestDTO;
import com.aza.stationmanagement.dto.pump.PumpResponseDTO;
import com.aza.stationmanagement.service.interfaces.PumpService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pumps")
@RequiredArgsConstructor
public class PumpController {

    private final PumpService pumpService;


    @PostMapping
    public ResponseEntity<PumpResponseDTO> create(
            @Valid @RequestBody PumpRequestDTO requestDTO
    ) {
        PumpResponseDTO response = pumpService.create(requestDTO);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    @GetMapping("/{id}")
    public ResponseEntity<PumpResponseDTO> findById(
            @PathVariable Long id
    ) {
        PumpResponseDTO response = pumpService.findById(id);

        return ResponseEntity.ok(response);
    }


    @GetMapping
    public ResponseEntity<List<PumpResponseDTO>> findAll() {
        List<PumpResponseDTO> response = pumpService.findAll();

        return ResponseEntity.ok(response);
    }


    @GetMapping("/station/{stationId}")
    public ResponseEntity<List<PumpResponseDTO>> findAllByStationId(
            @PathVariable Long stationId
    ) {
        List<PumpResponseDTO> response =
                pumpService.findAllByStationId(stationId);

        return ResponseEntity.ok(response);
    }
}