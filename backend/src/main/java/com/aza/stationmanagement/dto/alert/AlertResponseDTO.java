package com.aza.stationmanagement.dto.alert;

import com.aza.stationmanagement.entities.enums.AlertSeverity;
import com.aza.stationmanagement.entities.enums.AlertStatus;
import com.aza.stationmanagement.entities.enums.AlertType;
import com.aza.stationmanagement.entities.enums.Unit;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class AlertResponseDTO {
    private Long id;
    private String code;
    private AlertType alertType;
    private AlertSeverity alertSeverity;
    private AlertStatus alertStatus;
    private String title;
    private String message;
    private double observedValue;
    private double expectedValue;
    private Unit unit;
    private LocalDateTime createdAt;
    private LocalDateTime lastDetectedAt;
    private LocalDateTime acknowledgedAt;
    private LocalDateTime resolvedAt;
    private String resolutionComment;
    private Long tankId;
    private String tankCode;
    private Long stationId;
    private Long acknowledgedById;
    private Long resolvedById;
    private String investigationNote;
    private LocalDateTime investigatedAt;
    private Long investigatedById;
    private Long sourceMeasureId;
}
