package com.aza.stationmanagement.security;

import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.enums.UserStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class CustomUserDetails implements UserDetails {

    private final AppUser user;

    public CustomUserDetails(AppUser user) {
        this.user = user;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(
                new SimpleGrantedAuthority(
                        "ROLE_" + user.getRole().name()
                )
        );
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getUsername();
    }

    @Override
    public boolean isEnabled() {
        return user.getUserStatus() == UserStatus.ACTIVE;
    }

    public Long getUserId() {
        return user.getId();
    }

    public Long getStationId() {
        return user.getStation().getId();
    }

    public boolean isMustChangePassword() {
        return user.isMustChangePassword();
    }

    public long getTokenVersion() {
        return user.getTokenVersion();
    }
}
