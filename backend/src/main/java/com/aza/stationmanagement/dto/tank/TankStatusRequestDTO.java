package com.aza.stationmanagement.dto.tank;
import com.aza.stationmanagement.entities.enums.TankOperationalStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
@Getter @Setter
public class TankStatusRequestDTO {
    @NotNull private TankOperationalStatus operationalStatus;
}
