package com.repaircontrol.security;

import com.repaircontrol.security.AuthUser;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {
    private CurrentUser() {
    }

    public static AuthUser require() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUser user)) {
            throw new IllegalStateException("No authenticated user");
        }
        return user;
    }
}
