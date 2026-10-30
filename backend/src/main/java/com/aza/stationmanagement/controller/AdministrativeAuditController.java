package com.aza.stationmanagement.controller;
import com.aza.stationmanagement.entities.AdministrativeAudit;
import com.aza.stationmanagement.repository.AdministrativeAuditRepository;
import com.aza.stationmanagement.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.*;
@RestController @RequestMapping("/api/admin/stations/{stationId}/audit") @RequiredArgsConstructor
public class AdministrativeAuditController {
 private final AdministrativeAuditRepository repository;
 private final CurrentUserService current;
 @GetMapping @PreAuthorize("hasRole('ADMIN')")
 public Page<AdministrativeAudit> list(@PathVariable Long stationId,Pageable pageable){current.requireSameStation(stationId);return repository.findByStationIdOrderByCreatedAtDescIdDesc(stationId,pageable);}
}
