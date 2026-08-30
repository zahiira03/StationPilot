package com.aza.stationmanagement.dto.stockmovement;

import com.aza.stationmanagement.entities.enums.StockMovementType;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class StockMovementResponseDTO {
    private Long id;
    private Long shopItemId;
    private Long stationId;
    private Long performedByUserId;
    private StockMovementType movementType;
    private int quantity;
    private int stockBefore;
    private int stockAfter;
    private String reference;
    private String reason;
    private LocalDateTime createdAt;
}
