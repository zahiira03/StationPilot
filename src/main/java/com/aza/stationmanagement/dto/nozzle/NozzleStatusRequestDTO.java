package com.aza.stationmanagement.dto.nozzle;

import com.aza.stationmanagement.entities.enums.NozzleStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NozzleStatusRequestDTO {

    @NotNull(message = "Nozzle status is required")
    private NozzleStatus nozzleStatus;
}