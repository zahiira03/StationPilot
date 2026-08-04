package com.aza.stationmanagement.dto.appuser;

import com.aza.stationmanagement.entities.enums.UserStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AppUserStatusRequestDTO {

    @NotNull(message = "User status is required")
    private UserStatus userStatus;
}
