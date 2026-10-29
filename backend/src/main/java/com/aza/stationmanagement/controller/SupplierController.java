package com.aza.stationmanagement.controller;
import com.aza.stationmanagement.dto.supplier.*;
import com.aza.stationmanagement.service.interfaces.SupplierService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/suppliers") @RequiredArgsConstructor
public class SupplierController {
 private final SupplierService service;
 @PostMapping @PreAuthorize("hasRole('ADMIN')") public ResponseEntity<SupplierResponseDTO> create(@Valid @RequestBody SupplierRequestDTO dto){ return ResponseEntity.status(HttpStatus.CREATED).body(service.create(dto)); }
 @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public ResponseEntity<SupplierResponseDTO> update(@PathVariable Long id,@Valid @RequestBody SupplierRequestDTO dto){ return ResponseEntity.ok(service.update(id,dto)); }
 @PatchMapping("/{id}/status") @PreAuthorize("hasRole('ADMIN')") public ResponseEntity<SupplierResponseDTO> status(@PathVariable Long id,@Valid @RequestBody SupplierStatusDTO dto){ return ResponseEntity.ok(service.changeStatus(id,dto.getStatus())); }
 @GetMapping("/{id}") @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')") public ResponseEntity<SupplierResponseDTO> one(@PathVariable Long id){ return ResponseEntity.ok(service.findById(id)); }
 @GetMapping @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')") public ResponseEntity<List<SupplierResponseDTO>> all(@RequestParam(defaultValue="false") boolean activeOnly){ return ResponseEntity.ok(service.findAll(activeOnly)); }
}
