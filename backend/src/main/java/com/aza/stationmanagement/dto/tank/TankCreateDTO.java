package com.aza.stationmanagement.dto.tank;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
@Getter @Setter
public class TankCreateDTO {
    @NotBlank @Size(max=50) private String code;
    @NotBlank @Size(max=100) private String name;
    @NotNull @Positive private Double capacity;
    @NotNull @Positive private Double usableCapacity;
    @NotNull @PositiveOrZero private Double minimumOperationalStock;
    @NotNull @Positive private Double criticalLevel;
    @NotNull @Positive private Double minimumAlertLevel;
    @NotNull @PositiveOrZero private Double allowedDifferenceThreshold;
    @Size(max=255) private String location;
    @NotNull @Positive private Long stationId;
    @NotNull @Positive private Long gradeId;
}
