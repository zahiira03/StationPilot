package com.aza.stationmanagement.dto.nozzle;

import com.aza.stationmanagement.entities.enums.NozzleStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NozzleRequestDTO {

    @NotBlank(message = "Nozzle code is required")
    @Size(max = 20, message = "Nozzle code must not exceed 20 characters")
    private String code;

    @NotNull(message = "Nozzle status is required")
    private NozzleStatus nozzleStatus;

    @Size(max = 50, message = "Serial number must not exceed 50 characters")
    private String serialNumber;

    @NotNull(message = "Flow rate is required")
    @Positive(message = "Flow rate must be greater than zero")
    private Double flowRate;


    @NotNull(message = "Grade id is required")
    private Long gradeId;
}