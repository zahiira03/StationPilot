package com.aza.stationmanagement.dto.cashregistersession;

import com.aza.stationmanagement.entities.enums.CashRegisterSessionStatus;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class CashRegisterSessionResponseDTO {
    private Long id;
    private String reference;
    private Long stationId;
    private Long cashierId;
    private CashRegisterSessionStatus status;
    private BigDecimal openingBalance;
    private BigDecimal expectedClosingBalance;
    private BigDecimal actualClosingBalance;
    private BigDecimal difference;
    private LocalDateTime openedAt;
    private LocalDateTime closedAt;
}
