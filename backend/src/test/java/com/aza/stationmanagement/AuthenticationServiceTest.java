package com.aza.stationmanagement;

import com.aza.stationmanagement.dto.auth.LoginRequestDTO;
import com.aza.stationmanagement.dto.auth.LoginResponseDTO;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.Station;
import com.aza.stationmanagement.entities.enums.RoleType;
import com.aza.stationmanagement.entities.enums.UserStatus;
import com.aza.stationmanagement.security.CustomUserDetails;
import com.aza.stationmanagement.security.JwtService;
import com.aza.stationmanagement.service.AuthenticationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {
    @org.mockito.Mock com.aza.stationmanagement.security.LoginAttemptService loginAttempts;
    @Mock AuthenticationManager authenticationManager;
    @Mock JwtService jwtService;
    @Mock Authentication authentication;
    @InjectMocks AuthenticationService authenticationService;

    @Test
    void loginReturnsMandatoryPasswordChangeFlag() {
        AppUser user = new AppUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setPassword("encoded-password");
        user.setRole(RoleType.ADMIN);
        user.setUserStatus(UserStatus.ACTIVE);
        user.setMustChangePassword(true);
        Station station = new Station();
        station.setId(2L);
        user.setStation(station);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(new CustomUserDetails(user));
        when(jwtService.generateToken(authentication)).thenReturn("jwt-token");

        LoginResponseDTO response = authenticationService.login(
                new LoginRequestDTO(" Admin ", "password")
        );

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600);
        assertThat(response.mustChangePassword()).isTrue();
    }
}
