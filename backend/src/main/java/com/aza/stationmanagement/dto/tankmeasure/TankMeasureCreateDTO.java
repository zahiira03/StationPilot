package com.aza.stationmanagement.dto.tankmeasure;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TankMeasureCreateDTO {
    @PositiveOrZero
    private double measuredStock;

    private Double temperature;

    @PositiveOrZero
    private Double waterLevel;

    @Size(max = 500)
    private String remark;
}
