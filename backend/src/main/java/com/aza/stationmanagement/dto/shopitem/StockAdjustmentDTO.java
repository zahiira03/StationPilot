package com.aza.stationmanagement.dto.shopitem;

import com.aza.stationmanagement.entities.enums.StockMovementType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StockAdjustmentDTO {

    @NotNull
    private StockMovementType movementType;

    @NotNull
    private Integer quantityChange;

    @NotBlank
    @Size(max = 500)
    private String reason;

    @Size(max = 100)
    private String reference;
}
