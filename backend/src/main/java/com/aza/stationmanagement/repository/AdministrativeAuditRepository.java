package com.aza.stationmanagement.repository;
import com.aza.stationmanagement.entities.AdministrativeAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.*;
public interface AdministrativeAuditRepository extends JpaRepository<AdministrativeAudit,Long> {
 Page<AdministrativeAudit> findByStationIdOrderByCreatedAtDescIdDesc(Long stationId,Pageable pageable);
}
