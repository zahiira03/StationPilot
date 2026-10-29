package com.aza.stationmanagement.security;

import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.repository.StationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CurrentUserService {
    private final StationRepository stationRepository;

    public Long userId() { return requiredLongClaim("userId"); }
    public Long stationId() { return requiredLongClaim("stationId"); }

    public boolean isAdmin() {
        return hasRole("ADMIN");
    }

    public boolean hasRole(String role) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }

    public void requireAnyRole(String... roles) {
        for (String role : roles) {
            if (hasRole(role)) return;
        }
        throw new AccessDeniedException("You are not authorized to perform this stock operation");
    }

    public void requireSameStation(Long targetStationId) {
        if (isAdmin()) {
            if (!stationRepository.existsByIdAndCreatedById(targetStationId, userId())) {
                throw new AccessDeniedException("You can only access stations that you created");
            }
            return;
        }

        if (!stationId().equals(targetStationId)) {
            throw new AccessDeniedException("You cannot access resources from another station");
        }
    }

    private Long requiredLongClaim(String name) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new BusinessRuleException("Authenticated user context is unavailable");
        }
        Number value = jwt.getClaim(name);
        if (value == null) throw new BusinessRuleException("Missing JWT claim: " + name);
        return value.longValue();
    }
}
