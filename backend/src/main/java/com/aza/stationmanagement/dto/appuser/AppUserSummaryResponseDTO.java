package com.aza.stationmanagement.dto.appuser;

import com.aza.stationmanagement.entities.enums.RoleType;
import com.aza.stationmanagement.entities.enums.UserStatus;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AppUserSummaryResponseDTO {

    private Long id;
    private String code;
    private String firstName;
    private String lastName;
    private String username;
    private RoleType role;
    private UserStatus userStatus;
    private Long stationId;
    private String stationName;
}
