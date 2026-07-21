package com.aza.stationmanagement.dto.pump;

import com.aza.stationmanagement.entities.enums.PumpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PumpResponseDTO {

    private Long id;

    private String code;

    private String name;

    private String serialNumber;

    private double totalDispensedVolume;

    private String islandCode;

    private PumpStatus pumpStatus;

    private Long stationId;

    private String stationCode;

    private String stationName;
}