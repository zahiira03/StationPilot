package com.aza.stationmanagement.dto.delivery;
import com.aza.stationmanagement.entities.enums.ReceptionDetailStatus;
import lombok.*;
@Getter @Setter
public class ReceptionDetailResponseDTO {
 private Long id; private Long tankId; private String tankCode; private Long gradeId; private String gradeName;
 private double documentQuantity; private Double meterQuantity; private Double measuredQuantity; private Double acceptedQuantity;
 private Double differenceQuantity; private Double differencePercentage; private Boolean withinTolerance;
 private String compartmentNumber; private String remarks; private ReceptionDetailStatus detailStatus;
 private Long beforeMeasureId; private Long afterMeasureId;
}
