package com.aza.stationmanagement.dto.transaction;

import com.aza.stationmanagement.entities.enums.TransactionType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TransactionStartDTO {

    @NotNull(message = "Nozzle id is required")
    private Long nozzleId;

    @NotNull(message = "Operator id is required")
    private Long operatorId;

    @NotNull(message = "Transaction type is required")
    private TransactionType transactionType;

    @NotNull(message = "Requested value is required")
    @Positive(message = "Requested value must be greater than zero")
    private Double requestedValue;
}