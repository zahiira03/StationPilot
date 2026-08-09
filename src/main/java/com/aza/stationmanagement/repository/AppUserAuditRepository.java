package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.AppUserAudit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserAuditRepository extends JpaRepository<AppUserAudit, Long> {
}
