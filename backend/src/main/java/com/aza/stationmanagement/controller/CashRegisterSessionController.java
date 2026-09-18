package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.cashregistersession.CashRegisterCloseDTO;
import com.aza.stationmanagement.dto.cashregistersession.CashRegisterOpenDTO;
import com.aza.stationmanagement.dto.cashregistersession.CashRegisterSessionResponseDTO;
import com.aza.stationmanagement.service.interfaces.CashRegisterSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cash-register-sessions")
@RequiredArgsConstructor
public class CashRegisterSessionController {

    private final CashRegisterSessionService sessionService;

    @PostMapping("/open")
    @PreAuthorize("hasRole('CASHIER')")
    public ResponseEntity<CashRegisterSessionResponseDTO> open(
            @Valid @RequestBody CashRegisterOpenDTO requestDTO
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sessionService.open(requestDTO));
    }

    @PostMapping("/{sessionId}/close")
    @PreAuthorize("hasRole('CASHIER')")
    public ResponseEntity<CashRegisterSessionResponseDTO> close(
            @PathVariable Long sessionId,
            @Valid @RequestBody CashRegisterCloseDTO requestDTO
    ) {
        return ResponseEntity.ok(sessionService.close(sessionId, requestDTO));
    }

    @GetMapping("/current")
    @PreAuthorize("hasRole('CASHIER')")
    public ResponseEntity<CashRegisterSessionResponseDTO> findCurrent() {
        return ResponseEntity.ok(sessionService.findCurrent());
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CASHIER')")
    public ResponseEntity<Page<CashRegisterSessionResponseDTO>> findMine(Pageable pageable) {
        return ResponseEntity.ok(sessionService.findMine(pageable));
    }

    @GetMapping("/station/{stationId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<CashRegisterSessionResponseDTO>> findAllByStation(
            @PathVariable Long stationId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(sessionService.findAllByStation(stationId, pageable));
    }
}
