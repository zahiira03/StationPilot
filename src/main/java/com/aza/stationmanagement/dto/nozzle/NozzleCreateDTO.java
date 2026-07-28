package com.aza.stationmanagement.dto.nozzle;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NozzleCreateDTO {

    @NotBlank(message = "Nozzle code is required")
    @Size(max = 20, message = "Nozzle code must not exceed 20 characters")
    private String code;



    @Pattern(
            regexp = "^\\s*[A-Za-z0-9]{8,16}\\s*$",
            message = "Invalid serial number format"
    )
    private String serialNumber;


    @NotNull(message = "Flow rate is required")
    @Positive(message = "Flow rate must be greater than zero")
    private Double flowRate;


    @NotNull(message = "Pump id is required")
    @Positive(message = "Pump id must be greater than zero")
    private Long pumpId;

    @NotNull(message = "Grade id is required")
    @Positive(message = "Grade id must be greater than zero")
    private Long gradeId;
}