package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.appuser.AppUserCreateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserPasswordUpdateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserPasswordResetDTO;
import com.aza.stationmanagement.dto.appuser.AppUserProfileUpdateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserResponseDTO;
import com.aza.stationmanagement.dto.appuser.AppUserStatusRequestDTO;
import com.aza.stationmanagement.dto.appuser.AppUserSummaryResponseDTO;
import com.aza.stationmanagement.dto.appuser.AppUserUpdateDTO;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.AppUserAudit;
import com.aza.stationmanagement.entities.Station;
import com.aza.stationmanagement.entities.enums.RoleType;
import com.aza.stationmanagement.entities.enums.UserStatus;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.AppUserMapper;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.repository.AppUserAuditRepository;
import com.aza.stationmanagement.repository.SaleRepository;
import com.aza.stationmanagement.repository.SalePaymentRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.repository.TransactionRepository;
import com.aza.stationmanagement.service.interfaces.AppUserService;
import com.aza.stationmanagement.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.time.LocalDateTime;

import static com.aza.stationmanagement.utils.StringNormalizer.normalizeIdentifier;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppUserServiceImpl implements AppUserService {

    private final AppUserRepository appUserRepository;
    private final StationRepository stationRepository;
    private final TransactionRepository transactionRepository;
    private final SaleRepository saleRepository;
    private final SalePaymentRepository salePaymentRepository;
    private final AppUserAuditRepository auditRepository;
    private final com.aza.stationmanagement.service.AdministrativeAuditService administrativeAudit;
    private final AppUserMapper appUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;

    @Override
    @Transactional
    public AppUserResponseDTO create(AppUserCreateDTO requestDTO) {
        com.aza.stationmanagement.security.PasswordPolicy.validate(requestDTO.getPassword());
        String username = normalizeLowercase(requestDTO.getUsername());
        String email = normalizeLowercase(requestDTO.getEmail());

        validateUniqueValues(username, email);
        Station station = findStation(requestDTO.getStationId());
        currentUserService.requireSameStation(station.getId());

        AppUser appUser = appUserMapper.toEntity(requestDTO);
        appUser.setCode(generateCode(station));
        appUser.setFirstName(trimRequired(requestDTO.getFirstName(), "First name"));
        appUser.setLastName(trimRequired(requestDTO.getLastName(), "Last name"));
        appUser.setUsername(username);
        appUser.setEmail(email);
        appUser.setPhone(trimOptional(requestDTO.getPhone()));
        appUser.setPassword(passwordEncoder.encode(requestDTO.getPassword()));
        appUser.setUserStatus(UserStatus.ACTIVE);
        appUser.setMustChangePassword(true);
        appUser.setTokenVersion(0);
        appUser.setActivatedAt(null);
        appUser.setStation(station);

        AppUser saved = appUserRepository.save(appUser);
        audit(saved.getId(), "CREATED", "role=" + saved.getRole());
        return appUserMapper.toResponseDTO(saved);
    }

    @Override
    public AppUserResponseDTO findById(Long appUserId) {
        AppUser appUser = findAppUser(appUserId);
        currentUserService.requireSameStation(appUser.getStation().getId());
        return appUserMapper.toResponseDTO(appUser);
    }

    @Override
    public AppUserResponseDTO findOwnProfile() {
        return appUserMapper.toResponseDTO(findAppUser(currentUserService.userId()));
    }

    @Override
    @Transactional
    public AppUserResponseDTO updateOwnProfile(AppUserProfileUpdateDTO requestDTO) {
        AppUser appUser = findAppUser(currentUserService.userId());
        appUser.setPhone(trimOptional(requestDTO.getPhone()));
        appUser.setAddress(requestDTO.getAddress());
        AppUser saved = appUserRepository.save(appUser);
        audit(saved.getId(), "OWN_PROFILE_UPDATED", "Phone and address updated by account owner");
        return appUserMapper.toResponseDTO(saved);
    }


    @Override
    public List<AppUserSummaryResponseDTO> findAllByStation(Long stationId) {
        findStation(stationId);
        currentUserService.requireSameStation(stationId);

        return appUserRepository.findAllByStationIdOrderByLastNameAscFirstNameAsc(stationId).stream()
                .map(appUserMapper::toSummaryResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public AppUserResponseDTO update(Long appUserId, AppUserUpdateDTO requestDTO) {
        AppUser appUser = findAppUser(appUserId);
        currentUserService.requireSameStation(appUser.getStation().getId());

        if (!hasUpdate(requestDTO)) {
            throw new BusinessRuleException("At least one field must be provided for update");
        }

        if (requestDTO.getFirstName() != null) {
            appUser.setFirstName(trimRequired(requestDTO.getFirstName(), "First name"));
        }
        if (requestDTO.getLastName() != null) {
            appUser.setLastName(trimRequired(requestDTO.getLastName(), "Last name"));
        }
        if (requestDTO.getUsername() != null) {
            String username = normalizeLowercase(requestDTO.getUsername());
            if (appUserRepository.existsByUsernameAndIdNot(username, appUserId)) {
                throw new ResourceAlreadyExistsException("Another user with username " + username + " already exists");
            }
            appUser.setUsername(username);
        }
        if (requestDTO.getEmail() != null) {
            String email = normalizeLowercase(requestDTO.getEmail());
            if (appUserRepository.existsByEmailAndIdNot(email, appUserId)) {
                throw new ResourceAlreadyExistsException("Another user with email " + email + " already exists");
            }
            appUser.setEmail(email);
        }
        if (requestDTO.getPhone() != null) {
            appUser.setPhone(trimOptional(requestDTO.getPhone()));
        }
        if (requestDTO.getRole() != null) {
            if (currentUserService.userId().equals(appUserId) && requestDTO.getRole() != appUser.getRole()) {
                throw new BusinessRuleException("An administrator cannot modify their own role");
            }
            protectLastActiveAdmin(appUser, requestDTO.getRole(), appUser.getStation().getId(), appUser.getUserStatus());
            appUser.setRole(requestDTO.getRole());
        }
        if (requestDTO.getAddress() != null) {
            appUser.setAddress(requestDTO.getAddress());
        }
        if (requestDTO.getStationId() != null) {
            Station targetStation = findStation(requestDTO.getStationId());
            currentUserService.requireSameStation(targetStation.getId());
            protectLastActiveAdmin(appUser, appUser.getRole(), targetStation.getId(), appUser.getUserStatus());
            appUser.setStation(targetStation);
        }

        appUser.setTokenVersion(appUser.getTokenVersion()+1);
        AppUser saved = appUserRepository.save(appUser);
        audit(saved.getId(), "UPDATED", "Profile information updated");
        return appUserMapper.toResponseDTO(saved);
    }

    @Override
    @Transactional
    public AppUserResponseDTO changeStatus(Long appUserId, AppUserStatusRequestDTO requestDTO) {
        AppUser appUser = findAppUser(appUserId);
        currentUserService.requireSameStation(appUser.getStation().getId());
        UserStatus requestedStatus = requestDTO.getUserStatus();

        if (appUser.getUserStatus() == requestedStatus) {
            throw new BusinessRuleException("User already has status " + requestedStatus);
        }
        if (appUser.getUserStatus() == UserStatus.TERMINATED) {
            throw new BusinessRuleException("A terminated user cannot change status");
        }
        if (currentUserService.userId().equals(appUserId) && requestedStatus != UserStatus.ACTIVE) {
            throw new BusinessRuleException("An administrator cannot deactivate their own account");
        }
        protectLastActiveAdmin(appUser, appUser.getRole(), appUser.getStation().getId(), requestedStatus);

        appUser.setUserStatus(requestedStatus);
        if(requestedStatus==UserStatus.ACTIVE) appUser.setFailedLoginAttempts(0);
        appUser.setTokenVersion(appUser.getTokenVersion() + 1);
        AppUser saved = appUserRepository.save(appUser);
        audit(saved.getId(), "STATUS_CHANGED", "status=" + requestedStatus);
        return appUserMapper.toResponseDTO(saved);
    }

    @Override
    @Transactional
    public void changeOwnPassword(AppUserPasswordUpdateDTO requestDTO) {
        AppUser appUser = findAppUser(currentUserService.userId());
        if (!passwordEncoder.matches(requestDTO.getCurrentPassword(), appUser.getPassword())) {
            throw new BusinessRuleException("Current password is incorrect");
        }
        com.aza.stationmanagement.security.PasswordPolicy.validate(requestDTO.getNewPassword());
        appUser.setPassword(passwordEncoder.encode(requestDTO.getNewPassword()));
        appUser.setMustChangePassword(false);
        if (appUser.getActivatedAt() == null) {
            appUser.setActivatedAt(LocalDateTime.now());
        }
        appUser.setTokenVersion(appUser.getTokenVersion() + 1);
        appUserRepository.save(appUser);
        audit(appUser.getId(), "PASSWORD_CHANGED", "Password changed by account owner");
    }

    @Override
    @Transactional
    public void resetPassword(Long appUserId, AppUserPasswordResetDTO requestDTO) {
        AppUser appUser = findAppUser(appUserId);
        currentUserService.requireSameStation(appUser.getStation().getId());
        if (currentUserService.userId().equals(appUserId)) {
            throw new BusinessRuleException("Use the personal password change endpoint for your own account");
        }
        com.aza.stationmanagement.security.PasswordPolicy.validate(requestDTO.getTemporaryPassword());
        appUser.setPassword(passwordEncoder.encode(requestDTO.getTemporaryPassword()));
        appUser.setMustChangePassword(true);
        appUser.setTokenVersion(appUser.getTokenVersion() + 1);
        appUserRepository.save(appUser);
        audit(appUser.getId(), "PASSWORD_RESET", "Temporary password issued by administrator");
    }

    @Override
    @Transactional
    public void delete(Long appUserId) {
        AppUser appUser = findAppUser(appUserId);
        currentUserService.requireSameStation(appUser.getStation().getId());

        if (currentUserService.userId().equals(appUserId)) {
            throw new BusinessRuleException("An administrator cannot delete their own account");
        }
        protectLastActiveAdmin(appUser, appUser.getRole(), appUser.getStation().getId(), UserStatus.TERMINATED);

        if (appUser.getActivatedAt() != null) {
            throw new BusinessRuleException(
                    "An activated user cannot be deleted; change their status to TERMINATED instead");
        }

        if (transactionRepository.existsByOperatorId(appUserId)) {
            throw new BusinessRuleException("User cannot be deleted because it is used as a transaction operator");
        }
        if (saleRepository.existsByCashierId(appUserId)) {
            throw new BusinessRuleException("User cannot be deleted because it is used as a sale cashier");
        }
        if (salePaymentRepository.existsByCashierId(appUserId)) {
            throw new BusinessRuleException("User cannot be deleted because it is used as a payment cashier");
        }
        if (stationRepository.existsByCreatedById(appUserId)) {
            throw new BusinessRuleException("User cannot be deleted because they created one or more stations");
        }

        audit(appUser.getId(), "DELETED", "Account without business activity deleted");
        appUserRepository.delete(appUser);
    }

    private void validateUniqueValues(String username, String email) {
        if (appUserRepository.existsByUsername(username)) {
            throw new ResourceAlreadyExistsException("A user with username " + username + " already exists");
        }
        if (appUserRepository.existsByEmail(email)) {
            throw new ResourceAlreadyExistsException("A user with email " + email + " already exists");
        }
    }

    private boolean hasUpdate(AppUserUpdateDTO requestDTO) {
        return requestDTO.getFirstName() != null || requestDTO.getLastName() != null || requestDTO.getUsername() != null
                || requestDTO.getEmail() != null || requestDTO.getPhone() != null
                || requestDTO.getRole() != null || requestDTO.getStationId() != null
                || requestDTO.getAddress() != null;
    }

    private AppUser findAppUser(Long appUserId) {
        return appUserRepository.findById(appUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + appUserId));
    }

    private Station findStation(Long stationId) {
        return stationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Station not found with id: " + stationId));
    }

    private String normalizeLowercase(String value) {
        return trimRequired(value, "Value").toLowerCase(Locale.ROOT);
    }

    private String trimRequired(String value, String fieldName) {
        String trimmedValue = value == null ? null : value.trim();
        if (trimmedValue == null || trimmedValue.isEmpty()) {
            throw new BusinessRuleException(fieldName + " must not be blank");
        }
        return trimmedValue;
    }

    private String trimOptional(String value) {
        return value == null ? null : value.trim();
    }

    private String generateCode(Station station) {
        long sequence = appUserRepository.nextCodeSequenceValue();
        return "%s-USR-%04d".formatted(normalizeIdentifier(station.getCode()), sequence);
    }

    private void protectLastActiveAdmin(AppUser user, RoleType newRole, Long newStationId, UserStatus newStatus) {
        boolean leavesActiveAdminGroup = user.getRole() == RoleType.ADMIN
                && user.getUserStatus() == UserStatus.ACTIVE
                && (newRole != RoleType.ADMIN || newStatus != UserStatus.ACTIVE
                || !user.getStation().getId().equals(newStationId));
        if (leavesActiveAdminGroup && appUserRepository.countByStationIdAndRoleAndUserStatus(
                user.getStation().getId(), RoleType.ADMIN, UserStatus.ACTIVE) <= 1) {
            throw new BusinessRuleException("The station must keep at least one active administrator");
        }
    }

    private void audit(Long targetUserId, String action, String details) {
        AppUserAudit audit = new AppUserAudit();
        audit.setActorUserId(currentUserService.userId());
        audit.setTargetUserId(targetUserId);
        audit.setAction(action);
        audit.setDetails(details);
        audit.setCreatedAt(LocalDateTime.now());
        auditRepository.save(audit);
        Long stationId=appUserRepository.findById(targetUserId).map(u->u.getStation().getId()).orElse(currentUserService.stationId());
        administrativeAudit.record(currentUserService.userId(),stationId,action,"AppUser",targetUserId);
    }
}
