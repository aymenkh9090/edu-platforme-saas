package com.school.tenant.security;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class SecurityConfigTest {

    @Test
    void passwordEncoderShouldHashAndMatchPasswords() {
        SecurityConfig securityConfig = new SecurityConfig(Mockito.mock(JwtAuthFilter.class));

        PasswordEncoder encoder = securityConfig.passwordEncoder();
        String encoded = encoder.encode("admin123");

        assertNotNull(encoded);
        assertTrue(encoder.matches("admin123", encoded));
    }

    @Test
    void authenticationManagerShouldBeDelegatedToSpringConfiguration() throws Exception {
        AuthenticationConfiguration configuration = Mockito.mock(AuthenticationConfiguration.class);
        AuthenticationManager manager = Mockito.mock(AuthenticationManager.class);
        SecurityConfig securityConfig = new SecurityConfig(Mockito.mock(JwtAuthFilter.class));
        when(configuration.getAuthenticationManager()).thenReturn(manager);

        AuthenticationManager result = securityConfig.authenticationManager(configuration);

        assertSame(manager, result);
    }
}
