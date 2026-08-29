package com.aza.stationmanagement.dto.grade;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class GradePriceRequestDTO {

    @NotNull(message = "Price per liter is required")
    @Positive(message = "Price per liter must be greater than zero")
    private Double pricePerLiter;
}