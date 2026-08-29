package com.aza.stationmanagement.dto.pump;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PumpCreateDTO {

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


    @Pattern(
            regexp = "^\\s*[A-Za-z0-9]{8,16}\\s*$",
            message = "Invalid serial number format"
    )
    private String serialNumber;

    @NotBlank(message = "Island is required")
    @Size(max = 50, message = "Island must not exceed 50 characters")
    private String islandCode;

    @NotNull(message = "Station id is required")
    @Positive(message = "Station id must be greater than zero")
    private Long stationId;

}