package com.aza.stationmanagement.dto.sale;

import com.aza.stationmanagement.entities.enums.PaymentMethod;
import com.aza.stationmanagement.entities.enums.PaymentStatus;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class SalePaymentResponseDTO {
    private Long id;
    private PaymentMethod paymentMethod;
    private PaymentStatus status;
    private BigDecimal amount;
    private String externalReference;
    private LocalDateTime paidAt;
    private BigDecimal cashReceived;
    private BigDecimal changeGiven;
    private String failureReason;
    private String operationKey;
    private Long cashierId;
    private Long cashRegisterSessionId;
}
