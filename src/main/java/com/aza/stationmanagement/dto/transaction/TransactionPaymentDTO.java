package com.aza.stationmanagement.dto.transaction;

import com.aza.stationmanagement.entities.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TransactionPaymentDTO {

    @NotNull(message = "Cashier id is required")
    private Long cashierId;

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;
}