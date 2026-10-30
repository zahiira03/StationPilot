package com.aza.stationmanagement;

import com.aza.stationmanagement.dto.appuser.AppUserCreateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserPasswordUpdateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserProfileUpdateDTO;
import com.aza.stationmanagement.dto.appuser.AppUserStatusRequestDTO;
import com.aza.stationmanagement.dto.appuser.AppUserUpdateDTO;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.Address;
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
import com.aza.stationmanagement.service.impl.AppUserServiceImpl;
import com.aza.stationmanagement.security.CurrentUserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppUserServiceImplTest {
    @org.mockito.Mock com.aza.stationmanagement.service.AdministrativeAuditService administrativeAudit;

    @Mock AppUserRepository appUserRepository;
    @Mock StationRepository stationRepository;
    @Mock TransactionRepository transactionRepository;
    @Mock SaleRepository saleRepository;
    @Mock SalePaymentRepository salePaymentRepository;
    @Mock AppUserAuditRepository auditRepository;
    @Mock AppUserMapper appUserMapper;
    @Mock PasswordEncoder passwordEncoder;
    @Mock CurrentUserService currentUserService;
    @InjectMocks AppUserServiceImpl appUserService;

    @Test
    void createNormalizesValuesAndSetsActiveStatus() {
        AppUserCreateDTO request = createRequest();
        when(stationRepository.findById(2L)).thenReturn(Optional.of(station(2L)));
        when(appUserRepository.nextCodeSequenceValue()).thenReturn(1L);
        when(passwordEncoder.encode("Strong!Pass1")).thenReturn("encoded-password");
        when(appUserMapper.toEntity(request)).thenReturn(new AppUser());
        when(appUserRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        appUserService.create(request);

        ArgumentCaptor<AppUser> captured = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(captured.capture());
        assertThat(captured.getValue().getCode()).isEqualTo("ST001-USR-0001");
        assertThat(captured.getValue().getUsername()).isEqualTo("alice");
        assertThat(captured.getValue().getEmail()).isEqualTo("alice@example.com");
        assertThat(captured.getValue().getUserStatus()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void createRejectsDuplicateUsernameAndUnknownStation() {
        when(appUserRepository.existsByUsername("alice")).thenReturn(true);
        assertThatThrownBy(() -> appUserService.create(createRequest()))
                .isInstanceOf(ResourceAlreadyExistsException.class);

        when(appUserRepository.existsByUsername("alice")).thenReturn(false);
        when(stationRepository.findById(2L)).thenReturn(Optional.empty());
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
    void employeeCanReadAndUpdateOnlyOwnContactDetails() {
        AppUser user = user(UserStatus.ACTIVE);
        Address address = new Address();
        address.setStreet("12 avenue Hassan II");
        address.setCity("Rabat");
        address.setCountry("Maroc");
        AppUserProfileUpdateDTO request = new AppUserProfileUpdateDTO();
        request.setPhone("0612345678");
        request.setAddress(address);

        when(currentUserService.userId()).thenReturn(1L);
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(user));
        when(appUserRepository.save(user)).thenReturn(user);

        appUserService.findOwnProfile();
        appUserService.updateOwnProfile(request);

        assertThat(user.getPhone()).isEqualTo("0612345678");
        assertThat(user.getAddress()).isSameAs(address);
        verify(appUserRepository).save(user);
        verify(appUserMapper, org.mockito.Mockito.times(2)).toResponseDTO(user);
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
        when(currentUserService.userId()).thenReturn(1L);
        when(passwordEncoder.matches("oldpassword", user.getPassword())).thenReturn(true);
        when(passwordEncoder.encode("New!Password1")).thenReturn("encoded-newpassword");
        AppUserPasswordUpdateDTO password = new AppUserPasswordUpdateDTO();
        password.setCurrentPassword("oldpassword");
        password.setNewPassword("New!Password1");
        appUserService.changeOwnPassword(password);
        assertThat(user.getPassword()).isEqualTo("encoded-newpassword");

        when(currentUserService.userId()).thenReturn(2L);
        assertThatThrownBy(() -> appUserService.delete(1L)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deleteRejectsActivatedAccountAndKeepsItForTermination() {
        AppUser user = user(UserStatus.ACTIVE);
        user.setActivatedAt(LocalDateTime.now());
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(user));
        when(currentUserService.userId()).thenReturn(2L);

        assertThatThrownBy(() -> appUserService.delete(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("TERMINATED");
        verify(appUserRepository, never()).delete(any());
    }

    @Test
    void deleteAllowsUnactivatedAccountWithoutBusinessActivity() {
        AppUser user = user(UserStatus.ACTIVE);
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(user));
        when(currentUserService.userId()).thenReturn(2L);

        appUserService.delete(1L);

        verify(appUserRepository).delete(user);
    }

    private AppUserCreateDTO createRequest() {
        AppUserCreateDTO request = new AppUserCreateDTO();
        request.setFirstName(" Alice "); request.setLastName(" Smith ");
        request.setUsername(" Alice "); request.setEmail(" Alice@Example.COM "); request.setPassword("Strong!Pass1");
        request.setRole(RoleType.OPERATOR); request.setStationId(2L);
        return request;
    }

    private AppUser user(UserStatus status) {
        AppUser user = new AppUser(); user.setId(1L); user.setRole(RoleType.OPERATOR);
        user.setUserStatus(status); user.setStation(station(2L)); return user;
    }

    private Station station(Long id) {
        Station station = new Station(); station.setId(id); station.setCode("ST001"); station.setName("Station"); return station;
    }
}
