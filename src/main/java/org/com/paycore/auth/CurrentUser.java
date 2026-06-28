package org.com.paycore.auth;

import org.com.paycore.common.exception.BadRequestException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Helper to pull the authenticated user's id out of the SecurityContext. */
@Component
public class CurrentUser {

    public Long requireId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthenticatedUser u)) {
            throw new BadRequestException("No authenticated user");
        }
        return u.id();
    }
}