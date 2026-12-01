package io.github.infinityinside.roombooking.security;

import io.github.infinityinside.roombooking.error.UnauthorizedException;
import io.github.infinityinside.roombooking.grant.SystemGrants;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Who is making the current request. */
@Component
public class AuthenticatedUser {

    public long id() {
        return Long.parseLong(authentication().getName());
    }

    public boolean hasGrant(String code) {
        return authentication().getAuthorities().stream()
                .anyMatch(authority -> code.equals(authority.getAuthority()));
    }

    /** Codes of the user's active grants. */
    public Set<String> grantCodes() {
        return authentication().getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    public boolean isAdmin() {
        return hasGrant(SystemGrants.ADMIN);
    }

    private static Authentication authentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            throw new UnauthorizedException("Log in to continue.");
        }
        return authentication;
    }
}