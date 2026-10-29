package com.aza.stationmanagement.dto.station;

import com.aza.stationmanagement.entities.Address;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StationCreateDTO {

    @NotBlank(message = "Station code is required")
    @Size(max = 50, message = "Station code must not exceed 50 characters")
    private String code;

    @NotBlank(message = "Station name is required")
    @Size(max = 150, message = "Station name must not exceed 150 characters")
    private String name;

    @NotNull(message = "Address is required")
    @Valid
    private Address address;
    @DecimalMin("0.0") @DecimalMax("100.0")
    private Double deliveryTolerancePercentage = 0.5;

}
