package com.aza.stationmanagement.dto.nozzle;

import com.aza.stationmanagement.entities.enums.NozzleStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NozzleSummaryResponseDTO {

    private Long id;
    private String code;
    private NozzleStatus nozzleStatus;
    private double flowRate;

    private Long tankId;
    private String tankCode;
    private Long gradeId;
    private String gradeName;
}
