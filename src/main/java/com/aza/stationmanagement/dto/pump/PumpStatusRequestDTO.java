package com.aza.stationmanagement.dto.pump;

import com.aza.stationmanagement.entities.enums.PumpStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PumpStatusRequestDTO {

    @NotNull(message = "Pump status is required")
    private PumpStatus pumpStatus;
}