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
    private final org.springframework.context.ApplicationEventPublisher events;
    @org.springframework.beans.factory.annotation.Value("${app.tank.min-temperature-celsius:-5}") private double minimumTemperature=-5;
    @org.springframework.beans.factory.annotation.Value("${app.tank.max-temperature-celsius:40}") private double maximumTemperature=40;
    @org.springframework.beans.factory.annotation.Value("${app.tank.water-contamination-threshold-percent:1}") private double maximumWaterPercent=1;

    public void detectEnvironmentalAnomalies(com.aza.stationmanagement.entities.TankMeasure measure) {
        Tank tank=measure.getTank();
        Double temperature=measure.getTemperature();
        if(temperature!=null && (temperature<minimumTemperature || temperature>maximumTemperature)) {
            double expected=temperature<minimumTemperature?minimumTemperature:maximumTemperature;
            Alert alert=upsert(tank,AlertType.TEMPERATURE_ANOMALY,Math.abs(temperature-expected)>10?AlertSeverity.HIGH:AlertSeverity.MEDIUM,
                temperature,expected,"TempÃ©rature anormale","TempÃ©rature hors plage dans la cuve "+tank.getCode()+" : "+temperature+" Â°C.");
            alert.setUnit(Unit.CELSIUS);alert.setSourceMeasure(measure);alertRepository.save(alert);
        }
        Double water=measure.getWaterLevel();
        if(water!=null && measure.getMeasuredStock()>0) {
            double percent=100*water/measure.getMeasuredStock();
            if(percent>maximumWaterPercent) {
                Alert alert=upsert(tank,AlertType.WATER_CONTAMINATION,AlertSeverity.HIGH,percent,maximumWaterPercent,
                    "PrÃ©sence d'eau anormale","Eau dÃ©tectÃ©e dans la cuve "+tank.getCode()+" : "+Math.round(percent*100)/100.0+" %.");
                alert.setUnit(Unit.PERCENTAGE);alert.setSourceMeasure(measure);alertRepository.save(alert);
            }
        }
    }


    public void synchronizeStockLevel(Tank tank) {
        AlertType requiredType = levelType(tank.getStockLevel());
        alertRepository.findAllByTankIdAndAlertTypeInAndAlertStatusIn(tank.getId(), LEVEL_TYPES, ACTIVE)
                .forEach(alert -> {
                    if (alert.getAlertType() != requiredType) {
                        alert.setAlertStatus(AlertStatus.RESOLVED);
                        alert.setResolvedAt(LocalDateTime.now());
                        alert.setResolutionComment("RÃƒÂ©solution automatique : changement du niveau de stock");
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
                "Ãƒâ€°cart de stock dÃƒÂ©tectÃƒÂ©",
                "La cuve " + tank.getCode() + " prÃƒÂ©sente un ÃƒÂ©cart de " + difference + " L entre le stock mesurÃƒÂ© et thÃƒÂ©orique.");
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
        boolean notify=alert.getId()==null || alert.getAlertSeverity()!=severity;
        alert.setAlertSeverity(severity);
        alert.setTitle(title);
        alert.setMessage(message);
        alert.setObservedValue(observed);
        alert.setExpectedValue(expected);
        alert.setUnit(Unit.LITER);
        alert.setLastDetectedAt(now);
        Alert saved=alertRepository.save(alert);
        if(notify)events.publishEvent(new com.aza.stationmanagement.notification.AlertRaised(saved.getId(),tank.getStation().getId(),type.name(),severity.name(),title,message));
        return saved;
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
