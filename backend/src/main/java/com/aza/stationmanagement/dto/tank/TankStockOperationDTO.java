package com.aza.stationmanagement.dto.tank;
import com.aza.stationmanagement.entities.enums.StockMovementType;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
@Getter @Setter
public class TankStockOperationDTO {
    @NotBlank @Size(min=20, max=100) private String operationKey;
    @NotNull private StockMovementType movementType;
    @NotNull @Positive private Double quantity;
    @NotBlank @Size(max=500) private String reason;
    @Size(max=100) private String reference;
}
