package com.aza.stationmanagement.dto.appuser;

import com.aza.stationmanagement.entities.Address;
import com.aza.stationmanagement.entities.enums.RoleType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AppUserUpdateDTO {

    @Size(max = 50, message = "User code must not exceed 50 characters")
    private String code;

    @Size(max = 100, message = "First name must not exceed 100 characters")
    private String firstName;

    @Size(max = 100, message = "Last name must not exceed 100 characters")
    private String lastName;

    @Size(max = 100, message = "Username must not exceed 100 characters")
    private String username;

    @Email(message = "Invalid email format")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    private String email;

    @Pattern(regexp = "^\\+?[0-9]{8,15}$", message = "Invalid phone number format")
    private String phone;

    private RoleType role;
    private Long stationId;

    @Valid
    private Address address;
}
