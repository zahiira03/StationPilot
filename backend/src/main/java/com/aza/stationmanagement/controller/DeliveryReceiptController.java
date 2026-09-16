package com.aza.stationmanagement.controller;
import com.aza.stationmanagement.dto.delivery.*;
import com.aza.stationmanagement.service.interfaces.DeliveryReceiptService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/delivery-receipts") @RequiredArgsConstructor
public class DeliveryReceiptController {
 private final DeliveryReceiptService service;
 @PostMapping @PreAuthorize("hasRole('ADMIN')") public ResponseEntity<DeliveryReceiptResponseDTO> create(@Valid @RequestBody DeliveryReceiptCreateDTO dto){ return ResponseEntity.status(HttpStatus.CREATED).body(service.create(dto)); }
 @PostMapping("/{id}/details") @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')") public ResponseEntity<DeliveryReceiptResponseDTO> add(@PathVariable Long id,@Valid @RequestBody ReceptionDetailCreateDTO dto){ return ResponseEntity.status(HttpStatus.CREATED).body(service.addDetail(id,dto)); }
 @DeleteMapping("/{id}/details/{detailId}") @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')") public ResponseEntity<DeliveryReceiptResponseDTO> remove(@PathVariable Long id,@PathVariable Long detailId){ return ResponseEntity.ok(service.removeDetail(id,detailId)); }
 @PatchMapping("/{id}/start") @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')") public ResponseEntity<DeliveryReceiptResponseDTO> start(@PathVariable Long id){ return ResponseEntity.ok(service.start(id)); }
 @PatchMapping("/{id}/details/{detailId}/complete") @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')") public ResponseEntity<DeliveryReceiptResponseDTO> complete(@PathVariable Long id,@PathVariable Long detailId,@Valid @RequestBody ReceptionDetailCompleteDTO dto){ return ResponseEntity.ok(service.completeDetail(id,detailId,dto)); }
 @PatchMapping("/{id}/issue") @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')") public ResponseEntity<DeliveryReceiptResponseDTO> issue(@PathVariable Long id,@Valid @RequestBody IssueReportDTO dto){ return ResponseEntity.ok(service.reportIssue(id,dto.getIssue())); }
 @PatchMapping("/{id}/submit") @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')") public ResponseEntity<DeliveryReceiptResponseDTO> submit(@PathVariable Long id){ return ResponseEntity.ok(service.submit(id)); }
 @PatchMapping("/{id}/validate") @PreAuthorize("hasRole('ADMIN')") public ResponseEntity<DeliveryReceiptResponseDTO> validate(@PathVariable Long id,@Valid @RequestBody DecisionDTO dto){ return ResponseEntity.ok(service.validate(id,dto.getReason())); }
 @PatchMapping("/{id}/reject") @PreAuthorize("hasRole('ADMIN')") public ResponseEntity<DeliveryReceiptResponseDTO> reject(@PathVariable Long id,@Valid @RequestBody DecisionDTO dto){ return ResponseEntity.ok(service.reject(id,dto.getReason())); }
 @PatchMapping("/{id}/cancel") @PreAuthorize("hasRole('ADMIN')") public ResponseEntity<DeliveryReceiptResponseDTO> cancel(@PathVariable Long id,@Valid @RequestBody DecisionDTO dto){ return ResponseEntity.ok(service.cancel(id,dto.getReason())); }
 @GetMapping("/{id}") @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')") public ResponseEntity<DeliveryReceiptResponseDTO> one(@PathVariable Long id){ return ResponseEntity.ok(service.findById(id)); }
 @GetMapping("/stations/{stationId}") @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')") public ResponseEntity<Page<DeliveryReceiptResponseDTO>> all(@PathVariable Long stationId,Pageable pageable){ return ResponseEntity.ok(service.findAllByStation(stationId,pageable)); }
}
