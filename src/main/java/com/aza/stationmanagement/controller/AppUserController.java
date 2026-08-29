package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.dto.appuser.AppUserCreateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserPasswordUpdateDTO;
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

import java.util.List;

@RestController
@RequestMapping("/api/app-users")
@RequiredArgsConstructor
public class AppUserController {

    private final AppUserService appUserService;

    @PostMapping
    public ResponseEntity<AppUserResponseDTO> create(@Valid @RequestBody AppUserCreateDTO requestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appUserService.create(requestDTO));
    }

    @GetMapping("/{appUserId}")
    public ResponseEntity<AppUserResponseDTO> findById(@PathVariable Long appUserId) {
        return ResponseEntity.ok(appUserService.findById(appUserId));
    }



    @GetMapping("/stations/{stationId}")
    public ResponseEntity<List<AppUserSummaryResponseDTO>> findAllByStation(@PathVariable Long stationId) {
        return ResponseEntity.ok(appUserService.findAllByStation(stationId));
    }

    @PatchMapping("/{appUserId}")
    public ResponseEntity<AppUserResponseDTO> update(
            @PathVariable Long appUserId,
            @Valid @RequestBody AppUserUpdateDTO requestDTO
    ) {
        return ResponseEntity.ok(appUserService.update(appUserId, requestDTO));
    }

    @PatchMapping("/{appUserId}/status")
    public ResponseEntity<AppUserResponseDTO> changeStatus(
            @PathVariable Long appUserId,
            @Valid @RequestBody AppUserStatusRequestDTO requestDTO
    ) {
        return ResponseEntity.ok(appUserService.changeStatus(appUserId, requestDTO));
    }

    @PatchMapping("/{appUserId}/password")
    public ResponseEntity<Void> changePassword(
            @PathVariable Long appUserId,
            @Valid @RequestBody AppUserPasswordUpdateDTO requestDTO
    ) {
        appUserService.changePassword(appUserId, requestDTO);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{appUserId}")
    public ResponseEntity<Void> delete(@PathVariable Long appUserId) {
        appUserService.delete(appUserId);
        return ResponseEntity.noContent().build();
    }
}
