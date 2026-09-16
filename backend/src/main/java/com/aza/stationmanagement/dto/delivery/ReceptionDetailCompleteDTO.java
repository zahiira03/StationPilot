package com.aza.stationmanagement.dto.delivery;
import jakarta.validation.constraints.*;
import lombok.*;
@Getter @Setter
public class ReceptionDetailCompleteDTO {
 @NotNull @Positive private Long beforeMeasureId;
 @NotNull @Positive private Long afterMeasureId;
 @PositiveOrZero private Double meterQuantity;
 @Size(max=500) private String remarks;
}
