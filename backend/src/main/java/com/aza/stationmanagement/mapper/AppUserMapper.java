package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.appuser.AppUserCreateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserResponseDTO;
import com.aza.stationmanagement.dto.appuser.AppUserSummaryResponseDTO;
import com.aza.stationmanagement.entities.AppUser;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AppUserMapper {

    @Mapping(target = "failedLoginAttempts", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "userStatus", ignore = true)
    @Mapping(target = "mustChangePassword", ignore = true)
    @Mapping(target = "tokenVersion", ignore = true)
    @Mapping(target = "activatedAt", ignore = true)
    @Mapping(target = "station", ignore = true)
    AppUser toEntity(AppUserCreateDTO requestDTO);

    @Mapping(target = "stationId", source = "station.id")
    @Mapping(target = "stationCode", source = "station.code")
    @Mapping(target = "stationName", source = "station.name")
    AppUserResponseDTO toResponseDTO(AppUser appUser);

    @Mapping(target = "stationId", source = "station.id")
    @Mapping(target = "stationName", source = "station.name")
    AppUserSummaryResponseDTO toSummaryResponseDTO(AppUser appUser);
}
