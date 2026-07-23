package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.pump.*;
import com.aza.stationmanagement.service.interfaces.PumpService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RequiredArgsConstructor
@RequestMapping("/api/pumps")
@RestController
public class PumpController {

    /**
     * CHANGES :
     * use consistent request mapping .switch from /api/ to /api/pumps
     * in POST : switch from /stations/{stationId}/pumps to /station/{stationId}
     * in GET by id switch from /pumps/{pumpId} to /{pumpId} also use the same name in pathVariable instead of id -> pumpId
     * in Get all by station : switch from this /stations/{stationId}/pumps to this /stations/{stationId}
     * in PUT : switch from this /pumps/{pumpId} to this /{pumpId}
     * in PATCH : for changing the state : switch from /pumps/{pumpId}/status to this /{pumpId}/status
     * in DELETE : switch from /pumps/{pumpId} to /{pumpId}
     *
     * NOTES :
     * consider always using 3 dtos : PumpCreateDto PumpUpdateDto and PumpResponseDto
     * in POST PumpCreateDto with all the fields and return PumpResponseDto
     * in PUT : use PumpUpdateDto (same as PumpCreateDto but without id) pumpId passe it as path variable
     * for GET by id pass id as param and return PumpResponseDto
     * for PATCH to update the sate : u do not have to pass a dto like PumpStatusRequestDTO, pass only the pumpid and status as path variables
     */

    private final PumpService pumpService;


    // TODO : consider using station id inside PumpRequestDTO
    @PostMapping("/station/{stationId}")
    public ResponseEntity<PumpResponseDTO> create(@PathVariable Long stationId, @Valid @RequestBody PumpRequestDTO requestDTO) {
        PumpResponseDTO response = pumpService.create(stationId,requestDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{pumpId}")
    public ResponseEntity<PumpResponseDTO> findById(@PathVariable Long pumpId) {
        PumpResponseDTO response = pumpService.findById(pumpId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/stations/{stationId}")
    public ResponseEntity<List<IslandPumpsResponseDTO>> findAllByStation(@PathVariable Long stationId) {
        List<IslandPumpsResponseDTO> response = pumpService.findAllByStationGroupedByIsland(stationId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{pumpId}")
    public ResponseEntity<PumpResponseDTO> update(@PathVariable Long pumpId, @Valid @RequestBody PumpRequestDTO requestDTO) {
        PumpResponseDTO response = pumpService.update(pumpId, requestDTO);
        return ResponseEntity.ok(response);
    }

    // TODO : why not returning same response dto : PumpResponseDTO
    @PatchMapping("/pumps/{pumpId}/status")
    public ResponseEntity<PumpSummaryResponseDTO> changeStatus(@PathVariable Long pumpId, @Valid @RequestBody PumpStatusRequestDTO pumpStatusRequestDTO) {
        PumpSummaryResponseDTO response =  pumpService.changeStatus(pumpId, pumpStatusRequestDTO);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{pumpId}")
    public ResponseEntity<Void> delete(@PathVariable Long pumpId) {
        pumpService.delete(pumpId);
        return ResponseEntity.noContent().build();
    }
}