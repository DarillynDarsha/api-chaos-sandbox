package com.chaossandbox.service;

import com.chaossandbox.dto.AuthRequest;
import com.chaossandbox.dto.AuthResponse;
import com.chaossandbox.dto.RegisterRequest;
import com.chaossandbox.dto.UpdateProfileRequest;
import com.chaossandbox.entity.User;
import com.chaossandbox.repository.UserRepository;
import com.chaossandbox.security.JwtService;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to register with these details."
            );
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(
                passwordEncoder.encode(request.password())
        );

        User savedUser;

        try {
            savedUser = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to register with these details."
            );
        }

        String token = jwtService.generateToken(savedUser);

        return new AuthResponse(
                token,
                savedUser.getId(),
                savedUser.getFullName(),
                savedUser.getEmail()
        );
    }

    @Transactional(readOnly = true)
    public AuthResponse login(AuthRequest request) {

        String email = normalizeEmail(request.email());

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid email or password."
                ));

        if (!passwordEncoder.matches(
                request.password(),
                user.getPasswordHash())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password."
            );
        }

        String token = jwtService.generateToken(user);

        return new AuthResponse(
                token,
                user.getId(),
                user.getFullName(),
                user.getEmail()
        );
    }

    @Transactional
    public AuthResponse updateProfile(
            String authenticatedEmail,
            UpdateProfileRequest request) {

        User user = userRepository
                .findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found."
                ));

        String updatedEmail = normalizeEmail(request.email());
        String updatedName = request.fullName().trim();

        if (updatedName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Full name is required."
            );
        }

        if (!user.getEmail().equalsIgnoreCase(updatedEmail)
                && userRepository.existsByEmailIgnoreCase(updatedEmail)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This email address is already registered."
            );
        }

        user.setFullName(updatedName);
        user.setEmail(updatedEmail);

        try {
            User updatedUser = userRepository.saveAndFlush(user);

            String newToken = jwtService.generateToken(updatedUser);

            return new AuthResponse(
                    newToken,
                    updatedUser.getId(),
                    updatedUser.getFullName(),
                    updatedUser.getEmail()
            );

        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This email address is already registered."
            );
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
