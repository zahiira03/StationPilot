package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.transaction.TransactionCancelDTO;
import com.aza.stationmanagement.dto.transaction.TransactionPaymentDTO;
import com.aza.stationmanagement.dto.transaction.TransactionResponseDTO;
import com.aza.stationmanagement.dto.transaction.TransactionStartDTO;
import com.aza.stationmanagement.dto.transaction.TransactionSummaryResponseDTO;
import com.aza.stationmanagement.service.interfaces.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;


    @PostMapping
    public ResponseEntity<TransactionResponseDTO> start(@Valid @RequestBody TransactionStartDTO requestDTO) {

        TransactionResponseDTO response = transactionService.start(requestDTO);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    @GetMapping("/{transactionId}")
    public ResponseEntity<TransactionResponseDTO> findById(@PathVariable Long transactionId) {

        TransactionResponseDTO response = transactionService.findById(transactionId);

        return ResponseEntity.ok(response);
    }


    @GetMapping("/stations/{stationId}")
    public ResponseEntity<List<TransactionSummaryResponseDTO>> findAllByStation(@PathVariable Long stationId
    ) {

        List<TransactionSummaryResponseDTO> response = transactionService.findAllByStation(stationId);

        return ResponseEntity.ok(response);
    }


    @GetMapping("/pumps/{pumpId}")
    public ResponseEntity<List<TransactionSummaryResponseDTO>> findAllByPump(@PathVariable Long pumpId) {

        List<TransactionSummaryResponseDTO> response = transactionService.findAllByPump(pumpId);

        return ResponseEntity.ok(response);
    }


    @GetMapping("/nozzles/{nozzleId}")
    public ResponseEntity<List<TransactionSummaryResponseDTO>> findAllByNozzle(@PathVariable Long nozzleId) {

        List<TransactionSummaryResponseDTO> response = transactionService.findAllByNozzle(nozzleId);

        return ResponseEntity.ok(response);
    }


    @PatchMapping("/{transactionId}/complete")
    public ResponseEntity<TransactionResponseDTO> complete(
            @PathVariable Long transactionId
    ) {

        TransactionResponseDTO response = transactionService.complete(transactionId);

        return ResponseEntity.ok(response);
    }


    @PatchMapping("/{transactionId}/pay")
    public ResponseEntity<TransactionResponseDTO> pay(
            @PathVariable Long transactionId,
            @Valid @RequestBody TransactionPaymentDTO requestDTO
    ) {

        TransactionResponseDTO response = transactionService.pay(transactionId, requestDTO);

        return ResponseEntity.ok(response);
    }


    @PatchMapping("/{transactionId}/cancel")
    public ResponseEntity<TransactionResponseDTO> cancel(
            @PathVariable Long transactionId,
            @Valid @RequestBody TransactionCancelDTO requestDTO
    ) {

        TransactionResponseDTO response = transactionService.cancel(transactionId, requestDTO);

        return ResponseEntity.ok(response);
    }
}