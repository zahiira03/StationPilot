package com.aza.stationmanagement.dto.appuser;

import com.aza.stationmanagement.entities.Address;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AppUserProfileUpdateDTO {

    @Pattern(regexp = "^\\+?[0-9]{8,15}$", message = "Invalid phone number format")
    private String phone;

    @Valid
    @NotNull(message = "Address is required")
    private Address address;
}
