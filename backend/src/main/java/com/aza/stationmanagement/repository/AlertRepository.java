package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Alert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.aza.stationmanagement.entities.enums.AlertSeverity;
import com.aza.stationmanagement.entities.enums.AlertStatus;
import com.aza.stationmanagement.entities.enums.AlertType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {
    Optional<Alert> findFirstByTankIdAndAlertTypeAndAlertStatusIn(
            Long tankId, AlertType type, Collection<AlertStatus> statuses);
    List<Alert> findAllByTankIdAndAlertTypeInAndAlertStatusIn(
            Long tankId, Collection<AlertType> types, Collection<AlertStatus> statuses);
    Page<Alert> findAllByTankStationIdOrderByCreatedAtDesc(Long stationId, Pageable pageable);
    Page<Alert> findAllByTankStationIdAndAlertSeverityOrderByCreatedAtDesc(
            Long stationId, AlertSeverity severity, Pageable pageable);
    Page<Alert> findAllByTankStationIdAndAlertTypeInAndAlertStatusInOrderByCreatedAtDesc(
            Long stationId, Collection<AlertType> types, Collection<AlertStatus> statuses, Pageable pageable);
    Page<Alert> findAllByTankIdOrderByCreatedAtDesc(Long tankId, Pageable pageable);
    List<Alert> findAllBySourceMeasureIdAndAlertStatusIn(Long measureId, Collection<AlertStatus> statuses);
    Optional<Alert> findFirstBySourceMeasureIdAndAlertStatusIn(Long measureId, Collection<AlertStatus> statuses);
}
