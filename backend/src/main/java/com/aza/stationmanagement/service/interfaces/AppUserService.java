package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.appuser.AppUserCreateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserPasswordUpdateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserPasswordResetDTO;
import com.aza.stationmanagement.dto.appuser.AppUserProfileUpdateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserResponseDTO;
import com.aza.stationmanagement.dto.appuser.AppUserStatusRequestDTO;
import com.aza.stationmanagement.dto.appuser.AppUserSummaryResponseDTO;
import com.aza.stationmanagement.dto.appuser.AppUserUpdateDTO;

import java.util.List;

public interface AppUserService {

    AppUserResponseDTO create(AppUserCreateDTO requestDTO);
    AppUserResponseDTO findById(Long appUserId);
    AppUserResponseDTO findOwnProfile();
    AppUserResponseDTO updateOwnProfile(AppUserProfileUpdateDTO requestDTO);
    List<AppUserSummaryResponseDTO> findAllByStation(Long stationId);
    AppUserResponseDTO update(Long appUserId, AppUserUpdateDTO requestDTO);
    AppUserResponseDTO changeStatus(Long appUserId, AppUserStatusRequestDTO requestDTO);
    void changeOwnPassword(AppUserPasswordUpdateDTO requestDTO);
    void resetPassword(Long appUserId, AppUserPasswordResetDTO requestDTO);
    void delete(Long appUserId);
}
