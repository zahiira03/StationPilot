package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.appuser.AppUserCreateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserPasswordUpdateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserResponseDTO;
import com.aza.stationmanagement.dto.appuser.AppUserStatusRequestDTO;
import com.aza.stationmanagement.dto.appuser.AppUserSummaryResponseDTO;
import com.aza.stationmanagement.dto.appuser.AppUserUpdateDTO;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.Station;
import com.aza.stationmanagement.entities.enums.UserStatus;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.AppUserMapper;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.repository.TransactionRepository;
import com.aza.stationmanagement.service.interfaces.AppUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

import static com.aza.stationmanagement.utils.StringNormalizer.normalizeIdentifier;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppUserServiceImpl implements AppUserService {

    private final AppUserRepository appUserRepository;
    private final StationRepository stationRepository;
    private final TransactionRepository transactionRepository;
    private final AppUserMapper appUserMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public AppUserResponseDTO create(AppUserCreateDTO requestDTO) {
        String code = normalizeIdentifier(requestDTO.getCode());
        String username = normalizeLowercase(requestDTO.getUsername());
        String email = normalizeLowercase(requestDTO.getEmail());

        validateUniqueValues(code, username, email);

        AppUser appUser = appUserMapper.toEntity(requestDTO);
        appUser.setCode(code);
        appUser.setFirstName(trimRequired(requestDTO.getFirstName(), "First name"));
        appUser.setLastName(trimRequired(requestDTO.getLastName(), "Last name"));
        appUser.setUsername(username);
        appUser.setEmail(email);
        appUser.setPhone(trimOptional(requestDTO.getPhone()));
        appUser.setPassword(passwordEncoder.encode(requestDTO.getPassword()));
        appUser.setUserStatus(UserStatus.ACTIVE);
        appUser.setStation(findStation(requestDTO.getStationId()));

        return appUserMapper.toResponseDTO(appUserRepository.save(appUser));
    }

    @Override
    public AppUserResponseDTO findById(Long appUserId) {
        return appUserMapper.toResponseDTO(findAppUser(appUserId));
    }


    @Override
    public List<AppUserSummaryResponseDTO> findAllByStation(Long stationId) {
        findStation(stationId);

        return appUserRepository.findAllByStationIdOrderByLastNameAscFirstNameAsc(stationId).stream()
                .map(appUserMapper::toSummaryResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public AppUserResponseDTO update(Long appUserId, AppUserUpdateDTO requestDTO) {
        AppUser appUser = findAppUser(appUserId);

        if (!hasUpdate(requestDTO)) {
            throw new BusinessRuleException("At least one field must be provided for update");
        }

        if (requestDTO.getCode() != null) {
            String code = normalizeIdentifier(requestDTO.getCode());
            if (appUserRepository.existsByCodeAndIdNot(code, appUserId)) {
                throw new ResourceAlreadyExistsException("Another user with code " + code + " already exists");
            }
            appUser.setCode(code);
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
            appUser.setRole(requestDTO.getRole());
        }
        if (requestDTO.getAddress() != null) {
            appUser.setAddress(requestDTO.getAddress());
        }
        if (requestDTO.getStationId() != null) {
            appUser.setStation(findStation(requestDTO.getStationId()));
        }

        return appUserMapper.toResponseDTO(appUserRepository.save(appUser));
    }

    @Override
    @Transactional
    public AppUserResponseDTO changeStatus(Long appUserId, AppUserStatusRequestDTO requestDTO) {
        AppUser appUser = findAppUser(appUserId);
        UserStatus requestedStatus = requestDTO.getUserStatus();

        if (appUser.getUserStatus() == requestedStatus) {
            throw new BusinessRuleException("User already has status " + requestedStatus);
        }
        if (appUser.getUserStatus() == UserStatus.TERMINATED) {
            throw new BusinessRuleException("A terminated user cannot change status");
        }

        appUser.setUserStatus(requestedStatus);
        return appUserMapper.toResponseDTO(appUserRepository.save(appUser));
    }

    @Override
    @Transactional
    public void changePassword(Long appUserId, AppUserPasswordUpdateDTO requestDTO) {
        AppUser appUser = findAppUser(appUserId);
        appUser.setPassword(passwordEncoder.encode(requestDTO.getNewPassword()));
        appUserRepository.save(appUser);
    }

    @Override
    @Transactional
    public void delete(Long appUserId) {
        AppUser appUser = findAppUser(appUserId);

        if (transactionRepository.existsByOperatorId(appUserId)) {
            throw new BusinessRuleException("User cannot be deleted because it is used as a transaction operator");
        }
        if (transactionRepository.existsByCashierId(appUserId)) {
            throw new BusinessRuleException("User cannot be deleted because it is used as a transaction cashier");
        }

        appUserRepository.delete(appUser);
    }

    private void validateUniqueValues(String code, String username, String email) {
        if (appUserRepository.existsByCode(code)) {
            throw new ResourceAlreadyExistsException("A user with code " + code + " already exists");
        }
        if (appUserRepository.existsByUsername(username)) {
            throw new ResourceAlreadyExistsException("A user with username " + username + " already exists");
        }
        if (appUserRepository.existsByEmail(email)) {
            throw new ResourceAlreadyExistsException("A user with email " + email + " already exists");
        }
    }

    private boolean hasUpdate(AppUserUpdateDTO requestDTO) {
        return requestDTO.getCode() != null || requestDTO.getFirstName() != null
                || requestDTO.getLastName() != null || requestDTO.getUsername() != null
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
}
