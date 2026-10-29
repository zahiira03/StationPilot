package com.aza.stationmanagement.dto.fueltransaction;
import com.aza.stationmanagement.entities.enums.*;
import lombok.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
@Getter @Setter public class FuelTransactionResponseDTO {
 private Long id,nozzleId,pumpId,tankId,gradeId,operatorId,saleId;
 private String nozzleCode,pumpCode,tankCode,gradeName,operationKey,cancellationReason;
 private String operatorName,saleReference;
 private TransactionType transactionType; private TransactionStatus transactionStatus;
 private Double requestedVolume,requestedAmount,authorizedVolume,actualVolume,unitPrice,amount;
 private SaleStatus saleStatus; private BigDecimal amountPaid;
 private boolean reducedToAvailable; private LocalDateTime createdAt,startedAt,dispensedAt,cancelledAt;
}
