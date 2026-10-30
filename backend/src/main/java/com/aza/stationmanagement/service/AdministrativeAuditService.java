package com.aza.stationmanagement.service;
import com.aza.stationmanagement.entities.AdministrativeAudit;
import com.aza.stationmanagement.repository.AdministrativeAuditRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service @RequiredArgsConstructor
public class AdministrativeAuditService {
 private final AdministrativeAuditRepository repository;
 @Transactional public void record(Long actor,Long station,String action,String type,Long id) {
  AdministrativeAudit audit=new AdministrativeAudit();audit.setActorUserId(actor);audit.setStationId(station);
  audit.setAction(action);audit.setEntityType(type);audit.setEntityId(id);audit.setCreatedAt(java.time.LocalDateTime.now());repository.save(audit);
 }
}
