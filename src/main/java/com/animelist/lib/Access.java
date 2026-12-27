package com.animelist.lib;

import com.animelist.model.Role;
import org.springframework.security.core.Authentication;

public final class Access {
    private Access() {
    }

    public static boolean isAdmin(Authentication user) {
        return user.getAuthorities().stream()
                .anyMatch(a -> Role.RoleName.ADMIN.name().equals(a.getAuthority()));
    }
}
