package com.aza.stationmanagement.dto.nozzle;

import com.aza.stationmanagement.entities.enums.NozzleStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class NozzleResponseDTO {

    private Long id;

    private String code;

    private NozzleStatus nozzleStatus;

    private String serialNumber;

    private double flowRate;

    private double totalDispensedVolume;

    private LocalDate lastMaintenanceDate;

    // Pump aplatie
    private Long pumpId;
    private String pumpCode;

    // Tank and its derived grade
    private Long tankId;
    private String tankCode;
    private Long gradeId;
    private String gradeName;
    private double gradePricePerLiter;
}
