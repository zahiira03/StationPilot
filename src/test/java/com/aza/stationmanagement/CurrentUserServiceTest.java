package com.aza.stationmanagement;

import com.aza.stationmanagement.security.CurrentUserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrentUserServiceTest {
    private final CurrentUserService service = new CurrentUserService();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void acceptsResourceFromAuthenticatedUsersStation() {
        authenticate(7L, 3L);

        assertThatNoException().isThrownBy(() -> service.requireSameStation(3L));
    }

    @Test
    void rejectsResourceFromAnotherStation() {
        authenticate(7L, 3L);

        assertThatThrownBy(() -> service.requireSameStation(4L))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You cannot access resources from another station");
    }

    private void authenticate(Long userId, Long stationId) {
        Instant now = Instant.now();
        Jwt jwt = new Jwt("token", now, now.plusSeconds(300),
                java.util.Map.of("alg", "none"),
                java.util.Map.of("sub", "admin", "userId", userId, "stationId", stationId));
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }
}
