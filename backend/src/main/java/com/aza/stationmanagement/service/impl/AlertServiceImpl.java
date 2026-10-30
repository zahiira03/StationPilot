package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.alert.AlertResponseDTO;
import com.aza.stationmanagement.entities.Alert;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.Tank;
import com.aza.stationmanagement.entities.enums.AlertSeverity;
import com.aza.stationmanagement.entities.enums.AlertStatus;
import com.aza.stationmanagement.entities.enums.AlertType;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.AlertMapper;
import com.aza.stationmanagement.repository.AlertRepository;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.repository.TankRepository;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.interfaces.AlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AlertServiceImpl implements AlertService {
    private static final EnumSet<AlertType> COMMERCIAL_ALERTS = EnumSet.of(
            AlertType.CRITICAL_STOCK, AlertType.STOCK_UNAVAILABLE, AlertType.STOCK_EMPTY);
    private static final EnumSet<AlertStatus> ACTIVE_ALERTS = EnumSet.of(
            AlertStatus.OPEN, AlertStatus.ACKNOWLEDGED);
    private final AlertRepository alertRepository;
    private final TankRepository tankRepository;
    private final StationRepository stationRepository;
    private final AppUserRepository appUserRepository;
    private final AlertMapper alertMapper;
    private final CurrentUserService currentUserService;

    @Override
    public Page<AlertResponseDTO> findAllByStation(Long stationId, Pageable pageable) {
        if (!stationRepository.existsById(stationId))
            throw new ResourceNotFoundException("Station not found with id: " + stationId);
        currentUserService.requireSameStation(stationId);
        Page<Alert> alerts = currentUserService.hasRole("CASHIER")
                ? alertRepository.findAllByTankStationIdAndAlertTypeInAndAlertStatusInOrderByCreatedAtDesc(
                        stationId, COMMERCIAL_ALERTS, ACTIVE_ALERTS, pageable)
                : alertRepository.findAllByTankStationIdOrderByCreatedAtDesc(stationId, pageable);
        return alerts.map(alertMapper::toResponseDTO);
    }

    @Override
    @Transactional
    public AlertResponseDTO addInvestigation(Long alertId, String note) {
        currentUserService.requireAnyRole("ADMIN", "OPERATOR");
        Alert alert = requireAccessibleAlert(alertId);
        if (alert.getAlertStatus() == AlertStatus.RESOLVED)
            throw new BusinessRuleException("A resolved alert cannot receive an investigation note");
        alert.setInvestigationNote(note.trim());
        alert.setInvestigatedAt(LocalDateTime.now());
        alert.setInvestigatedBy(currentUser());
        return alertMapper.toResponseDTO(alertRepository.save(alert));
    }

    @Override
    public Page<AlertResponseDTO> findAllByTank(Long tankId, Pageable pageable) {
        Tank tank = requireAccessibleTank(tankId);
        if (currentUserService.hasRole("CASHIER"))
            throw new org.springframework.security.access.AccessDeniedException("Cashiers cannot access the complete tank alert history");
        return alertRepository.findAllByTankIdOrderByCreatedAtDesc(tank.getId(), pageable)
                .map(alertMapper::toResponseDTO);
    }

    @Override
    @Transactional
    public AlertResponseDTO acknowledge(Long alertId) {
        currentUserService.requireAnyRole("ADMIN", "OPERATOR");
        Alert alert = requireAccessibleAlert(alertId);
        if (alert.getAlertStatus() == AlertStatus.RESOLVED)
            throw new BusinessRuleException("A resolved alert cannot be acknowledged");
        if (alert.getAlertStatus() == AlertStatus.ACKNOWLEDGED)
            return alertMapper.toResponseDTO(alert);
        alert.setAlertStatus(AlertStatus.ACKNOWLEDGED);
        alert.setAcknowledgedAt(LocalDateTime.now());
        alert.setAcknowledgedBy(currentUser());
        return alertMapper.toResponseDTO(alertRepository.save(alert));
    }

    @Override
    @Transactional
    public AlertResponseDTO resolve(Long alertId, String comment) {
        currentUserService.requireAnyRole("ADMIN", "OPERATOR");
        Alert alert = requireAccessibleAlert(alertId);
        if (alert.getAlertStatus() == AlertStatus.RESOLVED)
            throw new BusinessRuleException("Alert is already resolved");
        if (!EnumSet.of(AlertType.STOCK_DISCREPANCY,AlertType.TEMPERATURE_ANOMALY,AlertType.WATER_CONTAMINATION).contains(alert.getAlertType()))
            throw new BusinessRuleException("Stock level alerts are resolved automatically when the stock level changes");
        if (alert.getAlertSeverity() == AlertSeverity.HIGH && !currentUserService.isAdmin())
            throw new org.springframework.security.access.AccessDeniedException("A high-severity anomaly must be resolved by an administrator");
        alert.setAlertStatus(AlertStatus.RESOLVED);
        alert.setResolvedAt(LocalDateTime.now());
        alert.setResolvedBy(currentUser());
        alert.setResolutionComment(comment.trim());
        return alertMapper.toResponseDTO(alertRepository.save(alert));
    }

    private Alert requireAccessibleAlert(Long id) {
        Alert alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found with id: " + id));
        currentUserService.requireSameStation(alert.getTank().getStation().getId());
        return alert;
    }

    private Tank requireAccessibleTank(Long id) {
        Tank tank = tankRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tank not found with id: " + id));
        currentUserService.requireSameStation(tank.getStation().getId());
        return tank;
    }

    private AppUser currentUser() {
        return appUserRepository.findById(currentUserService.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }
}
