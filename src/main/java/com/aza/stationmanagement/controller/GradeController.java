package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.grade.GradeCreateDTO;
import com.aza.stationmanagement.dto.grade.GradePriceRequestDTO;
import com.aza.stationmanagement.dto.grade.GradeResponseDTO;
import com.aza.stationmanagement.dto.grade.GradeUpdateDTO;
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

    @PostMapping
    public ResponseEntity<GradeResponseDTO> create(
            @Valid @RequestBody GradeCreateDTO requestDTO) {

        GradeResponseDTO response = gradeService.create(requestDTO);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/{gradeId}")
    public ResponseEntity<GradeResponseDTO> findById(
            @PathVariable Long gradeId) {

        GradeResponseDTO response =
                gradeService.findById(gradeId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/stations/{stationId}")
    public ResponseEntity<List<GradeResponseDTO>> findAllByStation(
            @PathVariable Long stationId) {

        List<GradeResponseDTO> response =
                gradeService.findAllByStation(stationId);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{gradeId}")
    public ResponseEntity<GradeResponseDTO> update(
            @PathVariable Long gradeId,
            @Valid @RequestBody GradeUpdateDTO requestDTO) {

        GradeResponseDTO response =
                gradeService.update(gradeId, requestDTO);

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{gradeId}/price")
    public ResponseEntity<GradeResponseDTO> updatePrice(
            @PathVariable Long gradeId,
            @Valid @RequestBody GradePriceRequestDTO requestDTO) {

        GradeResponseDTO response = gradeService.updatePrice(
                gradeId,
                requestDTO.getPricePerLiter()
        );

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{gradeId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long gradeId) {

        gradeService.delete(gradeId);

        return ResponseEntity.noContent().build();
    }
}