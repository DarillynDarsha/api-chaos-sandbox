package com.chaossandbox.service;

import com.chaossandbox.dto.AuthRequest;
import com.chaossandbox.dto.AuthResponse;
import com.chaossandbox.dto.RegisterRequest;
import com.chaossandbox.entity.User;
import com.chaossandbox.repository.UserRepository;
import com.chaossandbox.security.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        ReflectionTestUtils.setField(user, "id", 1L);
        user.setFullName("Test Developer");
        user.setEmail("developer@test.com");
        user.setPasswordHash("encoded-password");
    }

    @Test
    void shouldRegisterNewUser() {

        RegisterRequest request = new RegisterRequest(
                "Test Developer",
                "Developer@Test.com",
                "password123"
        );

        when(userRepository.existsByEmailIgnoreCase("developer@test.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("password123"))
                .thenReturn("encoded-password");

        when(userRepository.saveAndFlush(any(User.class)))
                .thenAnswer(invocation -> {
                    User savedUser = invocation.getArgument(0);
                    ReflectionTestUtils.setField(savedUser, "id", 1L);
                    return savedUser;
                });

        when(jwtService.generateToken(any(User.class)))
                .thenReturn("test-jwt-token");

        AuthResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals("test-jwt-token", response.token());
        assertEquals(1L, response.userId());
        assertEquals("Test Developer", response.fullName());
        assertEquals("developer@test.com", response.email());

        verify(passwordEncoder).encode("password123");
        verify(userRepository).saveAndFlush(any(User.class));
    }

    @Test
    void shouldRejectDuplicateEmail() {

        RegisterRequest request = new RegisterRequest(
                "Test Developer",
                "developer@test.com",
                "password123"
        );

        when(userRepository.existsByEmailIgnoreCase("developer@test.com"))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(request)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void shouldRejectConcurrentDuplicateRegistration() {

        RegisterRequest request = new RegisterRequest(
                "Test Developer",
                "developer@test.com",
                "password123"
        );

        when(userRepository.existsByEmailIgnoreCase("developer@test.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("password123"))
                .thenReturn("encoded-password");

        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Duplicate entry for uk_users_email"
                ));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(request)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void shouldLoginWithCorrectCredentials() {

        AuthRequest request = new AuthRequest(
                "developer@test.com",
                "password123"
        );

        when(userRepository.findByEmailIgnoreCase("developer@test.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("password123", "encoded-password"))
                .thenReturn(true);

        when(jwtService.generateToken(user))
                .thenReturn("test-jwt-token");

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("test-jwt-token", response.token());
        assertEquals(1L, response.userId());
        assertEquals("developer@test.com", response.email());
    }

    @Test
    void shouldRejectIncorrectPassword() {

        AuthRequest request = new AuthRequest(
                "developer@test.com",
                "wrong-password"
        );

        when(userRepository.findByEmailIgnoreCase("developer@test.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("wrong-password", "encoded-password"))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void shouldRejectUnknownEmail() {

        AuthRequest request = new AuthRequest(
                "unknown@test.com",
                "password123"
        );

        when(userRepository.findByEmailIgnoreCase("unknown@test.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }
}
