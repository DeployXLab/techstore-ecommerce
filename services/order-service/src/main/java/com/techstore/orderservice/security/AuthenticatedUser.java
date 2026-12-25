package com.techstore.orderservice.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Collection;
import java.util.List;

/**
 * The caller, built purely from JWT claims issued by user-service:
 * subject = email, {@code userId} claim, {@code roles} claim and an
 * optional {@code name}/{@code fullName} claim. This service has no
 * users table, so a newly registered customer who exists only in
 * user-service's database can still check out.
 */
public record AuthenticatedUser(
        Long id,
        String email,
        String name,
        List<String> roles
) {
    public Collection<? extends GrantedAuthority> authorities() {
        return roles.stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
    }

    public boolean isAdmin() {
        return roles.contains("ROLE_ADMIN");
    }
}
