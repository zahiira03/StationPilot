package com.aza.stationmanagement.dto.tankmeasure;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TankMeasureInvalidationDTO {
    @NotBlank
    @Size(max = 500)
    private String reason;
}
