package com.aza.stationmanagement.dto.transaction;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TransactionCompleteDTO {

    @NotNull(message = "Volume is required")
    @Positive(message = "Volume must be greater than zero")
    private Double volume;
}