package com.chaossandbox.security;

import com.chaossandbox.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private User user;

    private static final String SECRET =
            "local-dev-only-secret-change-before-deployment-2026";

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 60000);

        user = new User();
        ReflectionTestUtils.setField(user, "id", 1L);
        user.setEmail("developer@test.com");
        user.setFullName("Test Developer");
    }

    @Test
    void shouldGenerateToken() {
        String token = jwtService.generateToken(user);

        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    @Test
    void shouldExtractEmailFromToken() {
        String token = jwtService.generateToken(user);

        assertEquals(
                "developer@test.com",
                jwtService.extractEmail(token)
        );
    }

    @Test
    void shouldValidateCorrectTokenAndEmail() {
        String token = jwtService.generateToken(user);

        assertTrue(
                jwtService.isTokenValid(token, "developer@test.com")
        );
    }

    @Test
    void shouldValidateEmailIgnoringCase() {
        String token = jwtService.generateToken(user);

        assertTrue(
                jwtService.isTokenValid(token, "DEVELOPER@TEST.COM")
        );
    }

    @Test
    void shouldRejectDifferentEmail() {
        String token = jwtService.generateToken(user);

        assertFalse(
                jwtService.isTokenValid(token, "other@test.com")
        );
    }

    @Test
    void shouldRejectExpiredToken() {
        JwtService expiredJwtService = new JwtService(SECRET, -1000);

        String token = expiredJwtService.generateToken(user);

        assertFalse(
                expiredJwtService.isTokenValid(token, "developer@test.com")
        );
    }

    @Test
    void shouldRejectInvalidToken() {
        assertFalse(
                jwtService.isTokenValid("invalid.token.value", "developer@test.com")
        );
    }

    @Test
    void shouldRejectShortSecret() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtService("short-secret", 60000)
        );
    }
}
