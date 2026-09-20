package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.fueltransaction.DispenseCompleteDTO;
import com.aza.stationmanagement.dto.fueltransaction.FuelCancellationDTO;
import com.aza.stationmanagement.dto.fueltransaction.FuelPaymentDTO;
import com.aza.stationmanagement.dto.fueltransaction.FuelTransactionCreateDTO;
import com.aza.stationmanagement.dto.fueltransaction.FuelTransactionResponseDTO;
import com.aza.stationmanagement.dto.fueltransaction.UnpaidReportDTO;
import com.aza.stationmanagement.dto.sale.SaleResponseDTO;
import com.aza.stationmanagement.service.interfaces.FuelTransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fuel-transactions")
@RequiredArgsConstructor
public class FuelTransactionController {

    private final FuelTransactionService fuelTransactionService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<FuelTransactionResponseDTO> create(
            @Valid @RequestBody FuelTransactionCreateDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fuelTransactionService.create(request));
    }

    @PatchMapping("/{transactionId}/start")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<FuelTransactionResponseDTO> start(@PathVariable Long transactionId) {
        return ResponseEntity.ok(fuelTransactionService.start(transactionId));
    }

    @PatchMapping("/{transactionId}/complete")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<FuelTransactionResponseDTO> complete(
            @PathVariable Long transactionId,
            @Valid @RequestBody DispenseCompleteDTO request) {
        return ResponseEntity.ok(fuelTransactionService.complete(transactionId, request));
    }

    @PatchMapping("/{transactionId}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<FuelTransactionResponseDTO> cancel(
            @PathVariable Long transactionId,
            @Valid @RequestBody FuelCancellationDTO request) {
        return ResponseEntity.ok(fuelTransactionService.cancel(transactionId, request.getReason()));
    }

    @PostMapping("/{transactionId}/payments")
    @PreAuthorize("hasRole('CASHIER')")
    public ResponseEntity<SaleResponseDTO> pay(
            @PathVariable Long transactionId,
            @Valid @RequestBody FuelPaymentDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fuelTransactionService.pay(transactionId, request));
    }

    @PatchMapping("/{transactionId}/report-unpaid")
    @PreAuthorize("hasRole('CASHIER')")
    public ResponseEntity<SaleResponseDTO> reportUnpaid(
            @PathVariable Long transactionId,
            @Valid @RequestBody UnpaidReportDTO request) {
        return ResponseEntity.ok(fuelTransactionService.reportUnpaid(transactionId, request.getReason()));
    }

    @PatchMapping("/{transactionId}/confirm-unpaid")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SaleResponseDTO> confirmUnpaid(@PathVariable Long transactionId) {
        return ResponseEntity.ok(fuelTransactionService.confirmUnpaid(transactionId));
    }

    @GetMapping("/{transactionId}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','CASHIER')")
    public ResponseEntity<FuelTransactionResponseDTO> findById(@PathVariable Long transactionId) {
        return ResponseEntity.ok(fuelTransactionService.findById(transactionId));
    }

    @GetMapping("/stations/{stationId}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','CASHIER')")
    public ResponseEntity<Page<FuelTransactionResponseDTO>> findAllByStation(
            @PathVariable Long stationId,
            Pageable pageable) {
        return ResponseEntity.ok(fuelTransactionService.findAllByStation(stationId, pageable));
    }

    @GetMapping("/stations/{stationId}/awaiting-payment")
    @PreAuthorize("hasRole('CASHIER')")
    public ResponseEntity<Page<FuelTransactionResponseDTO>> findAwaitingPaymentByStation(
            @PathVariable Long stationId, Pageable pageable) {
        return ResponseEntity.ok(fuelTransactionService.findAwaitingPaymentByStation(stationId, pageable));
    }
}
