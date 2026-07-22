package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.grade.GradePriceRequestDTO;
import com.aza.stationmanagement.dto.grade.GradeRequestDTO;
import com.aza.stationmanagement.dto.grade.GradeResponseDTO;
import com.aza.stationmanagement.service.interfaces.GradeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class GradeController {

    private final GradeService gradeService;

    @PostMapping("/tanks/{tankId}/grade")
    public ResponseEntity<GradeResponseDTO> create(
            @PathVariable Long tankId,
            @Valid @RequestBody GradeRequestDTO requestDTO
    ) {
        GradeResponseDTO response =
                gradeService.create(tankId, requestDTO);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Find a grade by its id
    @GetMapping("/grades/{gradeId}")
    public ResponseEntity<GradeResponseDTO> findById(
            @PathVariable Long gradeId
    ) {
        GradeResponseDTO response = gradeService.findById(gradeId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/stations/{stationId}/grades")
    public ResponseEntity<List<GradeResponseDTO>> findAllByStation(
            @PathVariable Long stationId
    ) {
        return ResponseEntity.ok(
                gradeService.findAllByStation(stationId)
        );
    }

    @PutMapping("/grades/{gradeId}")
    public ResponseEntity<GradeResponseDTO> update(
            @PathVariable Long gradeId,
            @Valid @RequestBody GradeRequestDTO requestDTO
    ) {
        return ResponseEntity.ok(
                gradeService.update(gradeId, requestDTO)
        );
    }

    @PatchMapping("/grades/{gradeId}/price")
    public ResponseEntity<GradeResponseDTO> updatePrice(
            @PathVariable Long gradeId,
            @Valid @RequestBody GradePriceRequestDTO requestDTO
    ) {
        return ResponseEntity.ok(
                gradeService.updatePrice(gradeId, requestDTO)
        );
    }
}