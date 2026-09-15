package com.aza.stationmanagement.dto.tankmeasure;

import com.aza.stationmanagement.entities.enums.TankMeasureStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class TankMeasureResponseDTO {
    private Long id;
    private Long tankId;
    private String tankCode;
    private Long stationId;
    private double measuredStock;
    private double theoreticalStock;
    private double difference;
    private Double temperature;
    private Double waterLevel;
    private LocalDateTime measuredAt;
    private String remark;
    private Long performedById;
    private String performedByName;
    private TankMeasureStatus measureStatus;
    private LocalDateTime invalidatedAt;
    private Long invalidatedById;
    private String invalidationReason;
}
