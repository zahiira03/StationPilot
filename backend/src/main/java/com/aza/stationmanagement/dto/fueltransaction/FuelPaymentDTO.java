package com.aza.stationmanagement.dto.fueltransaction;
import com.aza.stationmanagement.entities.enums.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
@Getter @Setter public class FuelPaymentDTO {
 @NotNull private PaymentMethod paymentMethod;
 @NotNull @DecimalMin("0.01") private BigDecimal amount;
 @NotNull private PaymentStatus status;
 @DecimalMin("0.01") private BigDecimal cashReceived;
 @Size(max=100) private String externalReference;
 @Size(max=500) private String failureReason;
 @NotBlank @Size(min=12,max=100) private String operationKey;
}
