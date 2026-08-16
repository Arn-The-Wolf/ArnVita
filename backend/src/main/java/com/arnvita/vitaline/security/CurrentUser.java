package com.arnvita.vitaline.security;

import com.arnvita.vitaline.domain.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {
    private CurrentUser() {
    }

    public static User require() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof VitalineUserDetails details)) {
            throw new IllegalStateException("Authenticated user required.");
        }
        return details.getUser();
    }
}
