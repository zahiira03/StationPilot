package com.aza.stationmanagement.security;

import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.utils.StringNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomUserDetailsService implements UserDetailsService {

    private final AppUserRepository appUserRepository;

    @Override
    public UserDetails loadUserByUsername(String username) {
        String normalizedUsername =
                StringNormalizer.normalizeUsername(username);

        if (normalizedUsername == null ||
                normalizedUsername.isBlank()) {
            throw new UsernameNotFoundException(
                    "Invalid username or password"
            );
        }

        AppUser appUser = appUserRepository
                .findByUsername(normalizedUsername)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Invalid username or password"
                        )
                );

        return new CustomUserDetails(appUser);
    }
}