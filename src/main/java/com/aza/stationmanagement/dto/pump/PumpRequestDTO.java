package com.aza.stationmanagement.dto.pump;

import com.aza.stationmanagement.entities.enums.PumpStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PumpRequestDTO {

    @NotBlank(message = "Pump code is required")
    @Size(
            max = 20,
            message = "Pump code must not exceed 20 characters"
    )
    private String code;

    @Size(
            max = 100,
            message = "Pump name must not exceed 100 characters"
    )
    private String name;

    @Size(
            max = 50,
            message = "Serial number must not exceed 50 characters"
    )
    private String serialNumber;

    @Size(
            max = 50,
            message = "Island name must not exceed 50 characters"
    )
    private String island;

    private PumpStatus pumpStatus;

    @NotNull(message = "Station id is required")
    private Long stationId;
}