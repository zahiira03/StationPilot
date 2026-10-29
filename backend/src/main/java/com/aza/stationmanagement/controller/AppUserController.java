package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.appuser.AppUserCreateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserPasswordUpdateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserPasswordResetDTO;
import com.aza.stationmanagement.dto.appuser.AppUserProfileUpdateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserResponseDTO;
import com.aza.stationmanagement.dto.appuser.AppUserStatusRequestDTO;
import com.aza.stationmanagement.dto.appuser.AppUserSummaryResponseDTO;
import com.aza.stationmanagement.dto.appuser.AppUserUpdateDTO;
import com.aza.stationmanagement.service.interfaces.AppUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("/api/app-users")
@RequiredArgsConstructor
public class AppUserController {

    private final AppUserService appUserService;

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AppUserResponseDTO> findOwnProfile() {
        return ResponseEntity.ok(appUserService.findOwnProfile());
    }

    @PatchMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AppUserResponseDTO> updateOwnProfile(
            @Valid @RequestBody AppUserProfileUpdateDTO requestDTO
    ) {
        return ResponseEntity.ok(appUserService.updateOwnProfile(requestDTO));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AppUserResponseDTO> create(@Valid @RequestBody AppUserCreateDTO requestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appUserService.create(requestDTO));
    }

    @GetMapping("/{appUserId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AppUserResponseDTO> findById(@PathVariable Long appUserId) {
        return ResponseEntity.ok(appUserService.findById(appUserId));
    }



    @GetMapping("/stations/{stationId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AppUserSummaryResponseDTO>> findAllByStation(@PathVariable Long stationId) {
        return ResponseEntity.ok(appUserService.findAllByStation(stationId));
    }

    @PatchMapping("/{appUserId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AppUserResponseDTO> update(
            @PathVariable Long appUserId,
            @Valid @RequestBody AppUserUpdateDTO requestDTO
    ) {
        return ResponseEntity.ok(appUserService.update(appUserId, requestDTO));
    }

    @PatchMapping("/{appUserId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AppUserResponseDTO> changeStatus(
            @PathVariable Long appUserId,
            @Valid @RequestBody AppUserStatusRequestDTO requestDTO
    ) {
        return ResponseEntity.ok(appUserService.changeStatus(appUserId, requestDTO));
    }

    @PatchMapping("/me/password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> changeOwnPassword(
            @Valid @RequestBody AppUserPasswordUpdateDTO requestDTO
    ) {
        appUserService.changeOwnPassword(requestDTO);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{appUserId}/password-reset")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> resetPassword(
            @PathVariable Long appUserId,
            @Valid @RequestBody AppUserPasswordResetDTO requestDTO
    ) {
        appUserService.resetPassword(appUserId, requestDTO);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{appUserId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long appUserId) {
        appUserService.delete(appUserId);
        return ResponseEntity.noContent().build();
    }
}
