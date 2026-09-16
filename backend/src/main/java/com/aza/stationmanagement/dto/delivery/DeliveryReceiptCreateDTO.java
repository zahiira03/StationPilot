package com.aza.stationmanagement.dto.delivery;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDateTime;
@Getter @Setter
public class DeliveryReceiptCreateDTO {
 @NotNull @Positive private Long stationId;
 @NotNull @Positive private Long supplierId;
 @NotBlank @Size(max=100) private String supplierDeliveryNote;
 @NotBlank @Size(max=50) private String truckPlateNumber;
 @Size(max=50) private String trailerNumber;
 @Size(max=150) private String driverName;
 private LocalDateTime arrivalAt;
 @Size(max=1000) private String remarks;
}
