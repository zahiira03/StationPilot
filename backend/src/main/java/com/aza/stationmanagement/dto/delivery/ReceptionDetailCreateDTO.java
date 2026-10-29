package com.aza.stationmanagement.dto.delivery;
import jakarta.validation.constraints.*;
import lombok.*;
@Getter @Setter
public class ReceptionDetailCreateDTO {
 @NotNull @Positive private Long tankId;
 @NotNull @Positive private Double documentQuantity;
 @Size(max=50) private String compartmentNumber;
 @Size(max=500) private String remarks;
}
