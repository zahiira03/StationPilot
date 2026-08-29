package com.aza.stationmanagement.dto.appuser;

import com.aza.stationmanagement.entities.Address;
import com.aza.stationmanagement.entities.enums.RoleType;
import com.aza.stationmanagement.entities.enums.UserStatus;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AppUserResponseDTO {

    private Long id;
    private String code;
    private String firstName;
    private String lastName;
    private String username;
    private String email;
    private String phone;
    private RoleType role;
    private UserStatus userStatus;
    private boolean mustChangePassword;
    private Address address;
    private Long stationId;
    private String stationCode;
    private String stationName;
}
