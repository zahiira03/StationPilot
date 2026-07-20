package com.aza.stationmanagement.controller;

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
@RequestMapping("/api/grades")
@RequiredArgsConstructor
public class GradeController {

    private final GradeService gradeService;

    // Create a new grade
    @PostMapping
    public ResponseEntity<GradeResponseDTO> create(
            @Valid @RequestBody GradeRequestDTO requestDTO
    ) {
        GradeResponseDTO response = gradeService.create(requestDTO);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Find a grade by its id
    @GetMapping("/{id}")
    public ResponseEntity<GradeResponseDTO> findById(
            @PathVariable Long id
    ) {
        GradeResponseDTO response = gradeService.findById(id);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/stations/{stationId}/grades")
    public ResponseEntity<List<GradeResponseDTO>> findAllByStationId(
            @PathVariable Long stationId
    ) {
        List<GradeResponseDTO> response =
                gradeService.findAllByStationId(stationId);

        return ResponseEntity.ok(response);
    }
}