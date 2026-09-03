package com.aza.stationmanagement.dto.tank;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
@Getter @Setter
public class TankTransferDTO {
    @NotBlank @Size(min=20, max=100) private String operationKey;
    @NotNull @Positive private Long sourceTankId;
    @NotNull @Positive private Long destinationTankId;
    @NotNull @Positive private Double quantity;
    @NotBlank @Size(max=500) private String reason;
}
