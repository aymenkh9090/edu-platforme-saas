package com.school.tenant.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserPrincipalTest {

    @Test
    void shouldExposeSpringSecurityContract() {
        UserPrincipal principal = UserPrincipal.builder()
                .userId(9L)
                .tenantId("tenant-9")
                .userName("teacher")
                .password("secret")
                .role("ADMIN_ETAB")
                .build();

        assertEquals("teacher", principal.getUsername());
        assertEquals("secret", principal.getPassword());
        assertTrue(principal.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN_ETAB")));
        assertTrue(principal.isAccountNonExpired());
        assertTrue(principal.isAccountNonLocked());
        assertTrue(principal.isCredentialsNonExpired());
        assertTrue(principal.isEnabled());
    }
}
