package com.aza.stationmanagement.dto.grade;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class GradeCreateDTO {

    @NotBlank(message = "Grade code is required")
    @Size(max = 50, message = "Grade code must not exceed 50 characters")
    private String code;

    @NotBlank(message = "Grade name is required")
    @Size(max = 100, message = "Grade name must not exceed 100 characters")
    private String name;

    @NotNull(message = "Price per liter is required")
    @Positive(message = "Price per liter must be greater than zero")
    private Double pricePerLiter;

    @NotNull(message = "Station id is required")
    @Positive(message = "Station id must be greater than zero")
    private Long stationId;

}
