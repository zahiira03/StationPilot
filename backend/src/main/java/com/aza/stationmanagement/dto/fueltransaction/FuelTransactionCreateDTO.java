package com.aza.stationmanagement.dto.fueltransaction;
import com.aza.stationmanagement.entities.enums.TransactionType;
import jakarta.validation.constraints.*;
import lombok.*;
@Getter @Setter
public class FuelTransactionCreateDTO {
 @NotNull @Positive private Long nozzleId;
 @NotNull private TransactionType transactionType;
 @Positive private Double requestedVolume;
 @Positive private Double requestedAmount;
 private boolean acceptMaximumAvailable;
 @NotBlank @Size(min=12,max=100) private String operationKey;
}
