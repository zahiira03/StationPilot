package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.entities.Alert;
import com.aza.stationmanagement.entities.Tank;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.repository.AlertRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AlertLifecycleService {
    private static final EnumSet<AlertStatus> ACTIVE = EnumSet.of(AlertStatus.OPEN, AlertStatus.ACKNOWLEDGED);
    private static final EnumSet<AlertType> LEVEL_TYPES = EnumSet.of(
            AlertType.LOW_STOCK, AlertType.CRITICAL_STOCK,
            AlertType.STOCK_UNAVAILABLE, AlertType.STOCK_EMPTY);

    private final AlertRepository alertRepository;

    public void synchronizeStockLevel(Tank tank) {
        AlertType requiredType = levelType(tank.getStockLevel());
        alertRepository.findAllByTankIdAndAlertTypeInAndAlertStatusIn(tank.getId(), LEVEL_TYPES, ACTIVE)
                .forEach(alert -> {
                    if (alert.getAlertType() != requiredType) {
                        alert.setAlertStatus(AlertStatus.RESOLVED);
                        alert.setResolvedAt(LocalDateTime.now());
                        alert.setResolutionComment("Résolution automatique : changement du niveau de stock");
                        alertRepository.save(alert);
                    }
                });
        if (requiredType != null) {
            upsert(tank, requiredType, severityFor(requiredType), tank.getCurrentStock(), thresholdFor(tank, requiredType),
                    titleFor(requiredType), stockMessage(tank, requiredType));
        }
    }

    public Alert detectDiscrepancy(com.aza.stationmanagement.entities.TankMeasure measure) {
        Tank tank = measure.getTank();
        double measured = measure.getMeasuredStock();
        double theoretical = measure.getTheoreticalStock();
        double difference = measured - theoretical;
        double absoluteDifference = Math.abs(difference);
        if (absoluteDifference <= tank.getAllowedDifferenceThreshold()) return null;
        AlertSeverity severity = absoluteDifference > 2 * tank.getAllowedDifferenceThreshold()
                ? AlertSeverity.HIGH : AlertSeverity.MEDIUM;
        Alert alert = upsert(tank, AlertType.STOCK_DISCREPANCY, severity, measured, theoretical,
                "Écart de stock détecté",
                "La cuve " + tank.getCode() + " présente un écart de " + difference + " L entre le stock mesuré et théorique.");
        alert.setSourceMeasure(measure);
        return alertRepository.save(alert);
    }

    private Alert upsert(Tank tank, AlertType type, AlertSeverity severity, double observed,
                         double expected, String title, String message) {
        LocalDateTime now = LocalDateTime.now();
        Alert alert = alertRepository.findFirstByTankIdAndAlertTypeAndAlertStatusIn(tank.getId(), type, ACTIVE)
                .orElseGet(() -> {
                    Alert created = new Alert();
                    created.setCode("ALT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                    created.setTank(tank);
                    created.setAlertType(type);
                    created.setAlertStatus(AlertStatus.OPEN);
                    created.setCreatedAt(now);
                    return created;
                });
        alert.setAlertSeverity(severity);
        alert.setTitle(title);
        alert.setMessage(message);
        alert.setObservedValue(observed);
        alert.setExpectedValue(expected);
        alert.setUnit(Unit.LITER);
        alert.setLastDetectedAt(now);
        return alertRepository.save(alert);
    }

    private AlertType levelType(TankStockLevel level) {
        return switch (level) {
            case NORMAL -> null;
            case LOW -> AlertType.LOW_STOCK;
            case CRITICAL -> AlertType.CRITICAL_STOCK;
            case UNAVAILABLE -> AlertType.STOCK_UNAVAILABLE;
            case EMPTY -> AlertType.STOCK_EMPTY;
        };
    }

    private AlertSeverity severityFor(AlertType type) {
        return type == AlertType.LOW_STOCK ? AlertSeverity.LOW : AlertSeverity.HIGH;
    }

    private double thresholdFor(Tank tank, AlertType type) {
        return switch (type) {
            case LOW_STOCK -> tank.getMinimumAlertLevel();
            case CRITICAL_STOCK -> tank.getCriticalLevel();
            case STOCK_UNAVAILABLE, STOCK_EMPTY -> tank.getMinimumOperationalStock();
            default -> 0;
        };
    }

    private String titleFor(AlertType type) {
        return switch (type) {
            case LOW_STOCK -> "Stock faible";
            case CRITICAL_STOCK -> "Stock critique";
            case STOCK_UNAVAILABLE -> "Stock non vendable";
            case STOCK_EMPTY -> "Cuve vide";
            default -> "Alerte de cuve";
        };
    }

    private String stockMessage(Tank tank, AlertType type) {
        return titleFor(type) + " dans la cuve " + tank.getCode() + " : " + tank.getCurrentStock() + " L disponibles.";
    }
}
