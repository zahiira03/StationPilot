package com.aza.stationmanagement.dto.tank;
import com.aza.stationmanagement.entities.enums.*;
import lombok.Getter;
import lombok.Setter;
@Getter @Setter
public class TankResponseDTO {
    private Long id; private String code; private String name;
    private double capacity; private double usableCapacity; private double currentStock;
    private double sellableStock; private double minimumOperationalStock;
    private double criticalLevel; private double minimumAlertLevel;
    private double allowedDifferenceThreshold; private String location;
    private TankStockLevel stockLevel; private TankOperationalStatus operationalStatus;
    private Long stationId; private Long gradeId; private String gradeCode; private String gradeName;
}
