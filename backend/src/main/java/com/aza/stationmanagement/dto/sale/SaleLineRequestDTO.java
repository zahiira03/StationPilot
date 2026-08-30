package com.aza.stationmanagement.dto.sale;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SaleLineRequestDTO {

    @NotNull
    private Long shopItemId;

    @Min(1)
    private int quantity;
}
