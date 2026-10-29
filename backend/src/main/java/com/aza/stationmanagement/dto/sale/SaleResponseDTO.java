package com.aza.stationmanagement.dto.sale;

import com.aza.stationmanagement.entities.enums.SaleStatus;
import com.aza.stationmanagement.entities.enums.SaleType;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
public class SaleResponseDTO {
    private Long id;
    private String reference;
    private Long stationId;
    private Long cashierId;
    private Long cashRegisterSessionId;
    private SaleStatus status;
    private SaleType saleType;
    private Long fuelTransactionId;
    private BigDecimal subtotal;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;
    private BigDecimal amountPaid;
    private BigDecimal changeAmount;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
    private LocalDateTime cancelledAt;
    private LocalDateTime unpaidReportedAt;
    private Long unpaidReportedById;
    private String unpaidReason;
    private List<SaleLineResponseDTO> lines;
    private List<SalePaymentResponseDTO> payments;
}
