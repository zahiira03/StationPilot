package com.aza.stationmanagement.service;

import com.aza.stationmanagement.dto.auth.LoginRequestDTO;
import com.aza.stationmanagement.dto.auth.LoginResponseDTO;
import com.aza.stationmanagement.security.JwtService;
import com.aza.stationmanagement.security.CustomUserDetails;
import com.aza.stationmanagement.utils.StringNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private static final long TOKEN_EXPIRATION_SECONDS = 3600;

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final com.aza.stationmanagement.security.LoginAttemptService loginAttempts;

    public LoginResponseDTO login(LoginRequestDTO requestDTO) {
        String username = StringNormalizer
                .normalizeUsername(requestDTO.username());

        Authentication authentication;
        try { authentication = authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                username,
                                requestDTO.password()
                        )
                );
        } catch(org.springframework.security.authentication.BadCredentialsException error) {
            loginAttempts.failed(username);throw error;
        }
        loginAttempts.succeeded(username);

        String accessToken =
                jwtService.generateToken(authentication);

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        return new LoginResponseDTO(
                accessToken,
                "Bearer",
                TOKEN_EXPIRATION_SECONDS,
                userDetails.isMustChangePassword()
        );
    }
}
