package com.aza.stationmanagement.security;

import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.enums.UserStatus;
import com.aza.stationmanagement.repository.AppUserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final AppUserRepository appUserRepository;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Object principal = SecurityContextHolder.getContext().getAuthentication() == null
                ? null : SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (!(principal instanceof Jwt jwt)) {
            filterChain.doFilter(request, response);
            return;
        }

        Number userIdClaim = jwt.getClaim("userId");
        Number versionClaim = jwt.getClaim("tokenVersion");
        AppUser user = userIdClaim == null ? null : appUserRepository.findById(userIdClaim.longValue()).orElse(null);
        if (user == null || user.getUserStatus() != UserStatus.ACTIVE
                || versionClaim == null || user.getTokenVersion() != versionClaim.longValue()) {
            SecurityContextHolder.clearContext();
            authenticationEntryPoint.commence(request, response,
                    new BadCredentialsException("Token is no longer valid"));
            return;
        }

        boolean passwordEndpoint = request.getMethod().equals("PATCH")
                && request.getRequestURI().equals("/api/app-users/me/password");
        if (user.isMustChangePassword() && !passwordEndpoint) {
            accessDeniedHandler.handle(request, response,
                    new AccessDeniedException("Password change is required"));
            return;
        }
        filterChain.doFilter(request, response);
    }
}
