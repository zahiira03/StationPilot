package com.aza.stationmanagement;

import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.repository.StationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CurrentUserServiceTest {
    private final StationRepository stationRepository = mock(StationRepository.class);
    private final CurrentUserService service = new CurrentUserService(stationRepository);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void acceptsResourceFromAuthenticatedUsersStation() {
        authenticate(7L, 3L, "ROLE_OPERATOR");

        assertThatNoException().isThrownBy(() -> service.requireSameStation(3L));
    }

    @Test
    void rejectsResourceFromAnotherStation() {
        authenticate(7L, 3L, "ROLE_CASHIER");

        assertThatThrownBy(() -> service.requireSameStation(4L))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You cannot access resources from another station");
    }

    @Test
    void acceptsStationCreatedByAuthenticatedAdmin() {
        authenticate(7L, null, "ROLE_ADMIN");
        when(stationRepository.existsByIdAndCreatedById(3L, 7L)).thenReturn(true);

        assertThatNoException().isThrownBy(() -> service.requireSameStation(3L));
    }

    @Test
    void rejectsStationCreatedByAnotherAdmin() {
        authenticate(7L, null, "ROLE_ADMIN");
        when(stationRepository.existsByIdAndCreatedById(3L, 7L)).thenReturn(false);

        assertThatThrownBy(() -> service.requireSameStation(3L))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You can only access stations that you created");
    }

    private void authenticate(Long userId, Long stationId, String role) {
        Instant now = Instant.now();
        java.util.Map<String, Object> claims = new java.util.HashMap<>();
        claims.put("sub", "test-user");
        claims.put("userId", userId);
        if (stationId != null) claims.put("stationId", stationId);
        Jwt jwt = new Jwt("token", now, now.plusSeconds(300),
                java.util.Map.of("alg", "none"),
                claims);
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(
                jwt,
                java.util.List.of(new SimpleGrantedAuthority(role))
        ));
    }
}
