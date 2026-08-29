package com.aza.stationmanagement;

import com.aza.stationmanagement.dto.appuser.AppUserCreateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserPasswordUpdateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserStatusRequestDTO;
import com.aza.stationmanagement.dto.appuser.AppUserUpdateDTO;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.Station;
import com.aza.stationmanagement.entities.enums.RoleType;
import com.aza.stationmanagement.entities.enums.UserStatus;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.AppUserMapper;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.repository.TransactionRepository;
import com.aza.stationmanagement.service.impl.AppUserServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppUserServiceImplTest {

    @Mock AppUserRepository appUserRepository;
    @Mock StationRepository stationRepository;
    @Mock TransactionRepository transactionRepository;
    @Mock AppUserMapper appUserMapper;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks AppUserServiceImpl appUserService;

    @Test
    void createNormalizesValuesAndSetsActiveStatus() {
        AppUserCreateDTO request = createRequest();
        when(stationRepository.findById(2L)).thenReturn(Optional.of(station(2L)));
        when(appUserMapper.toEntity(request)).thenReturn(new AppUser());
        when(passwordEncoder.encode("password1")).thenReturn("encoded-password1");
        when(appUserRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        appUserService.create(request);

        ArgumentCaptor<AppUser> captured = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(captured.capture());
        assertThat(captured.getValue().getCode()).isEqualTo("USER-01");
        assertThat(captured.getValue().getUsername()).isEqualTo("alice");
        assertThat(captured.getValue().getEmail()).isEqualTo("alice@example.com");
        assertThat(captured.getValue().getUserStatus()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void createRejectsDuplicateCodeAndUnknownStation() {
        when(appUserRepository.existsByCode("USER-01")).thenReturn(true);
        assertThatThrownBy(() -> appUserService.create(createRequest()))
                .isInstanceOf(ResourceAlreadyExistsException.class);

        when(appUserRepository.existsByCode("USER-01")).thenReturn(false);
        when(stationRepository.findById(2L)).thenReturn(Optional.empty());
        when(appUserMapper.toEntity(any())).thenReturn(new AppUser());
        assertThatThrownBy(() -> appUserService.create(createRequest()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateRejectsEmptyRequestAndDuplicateUsername() {
        AppUser user = user(UserStatus.ACTIVE);
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(user));
        assertThatThrownBy(() -> appUserService.update(1L, new AppUserUpdateDTO()))
                .isInstanceOf(BusinessRuleException.class);

        AppUserUpdateDTO request = new AppUserUpdateDTO();
        request.setUsername("other");
        when(appUserRepository.existsByUsernameAndIdNot("other", 1L)).thenReturn(true);
        assertThatThrownBy(() -> appUserService.update(1L, request))
                .isInstanceOf(ResourceAlreadyExistsException.class);
    }

    @Test
    void changeStatusRejectsSameStatusAndTerminatedUser() {
        AppUser user = user(UserStatus.ACTIVE);
        AppUserStatusRequestDTO request = new AppUserStatusRequestDTO();
        request.setUserStatus(UserStatus.ACTIVE);
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(user));
        assertThatThrownBy(() -> appUserService.changeStatus(1L, request)).isInstanceOf(BusinessRuleException.class);

        user.setUserStatus(UserStatus.TERMINATED);
        request.setUserStatus(UserStatus.INACTIVE);
        assertThatThrownBy(() -> appUserService.changeStatus(1L, request)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void passwordChangeAndDeletionRespectBusinessRules() {
        AppUser user = user(UserStatus.ACTIVE);
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(user));
        AppUserPasswordUpdateDTO password = new AppUserPasswordUpdateDTO();
        password.setNewPassword("newpassword");
        when(passwordEncoder.encode("newpassword")).thenReturn("encoded-newpassword");
        appUserService.changePassword(1L, password);
        assertThat(user.getPassword()).isEqualTo("encoded-newpassword");

        when(transactionRepository.existsByOperatorId(1L)).thenReturn(true);
        assertThatThrownBy(() -> appUserService.delete(1L)).isInstanceOf(BusinessRuleException.class);
    }

    private AppUserCreateDTO createRequest() {
        AppUserCreateDTO request = new AppUserCreateDTO();
        request.setCode(" user-01 "); request.setFirstName(" Alice "); request.setLastName(" Smith ");
        request.setUsername(" Alice "); request.setEmail(" Alice@Example.COM "); request.setPassword("password1");
        request.setRole(RoleType.OPERATOR); request.setStationId(2L);
        return request;
    }

    private AppUser user(UserStatus status) {
        AppUser user = new AppUser(); user.setId(1L); user.setUserStatus(status); user.setStation(station(2L)); return user;
    }

    private Station station(Long id) {
        Station station = new Station(); station.setId(id); station.setName("Station"); return station;
    }
}
