package com.chaossandbox.service;

import com.chaossandbox.entity.Sandbox;
import com.chaossandbox.entity.User;
import com.chaossandbox.forwarding.TargetUrlValidator;
import com.chaossandbox.repository.SandboxRepository;
import com.chaossandbox.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class SandboxService {

    private final SandboxRepository sandboxRepository;
    private final UserRepository userRepository;
    private final TargetUrlValidator targetUrlValidator;

    public SandboxService(
            SandboxRepository sandboxRepository,
            UserRepository userRepository,
            TargetUrlValidator targetUrlValidator) {

        this.sandboxRepository = sandboxRepository;
        this.userRepository = userRepository;
        this.targetUrlValidator = targetUrlValidator;
    }

    // Get only the logged-in user's sandboxes
    public List<Sandbox> getAllSandboxes() {

        User currentUser = getCurrentUser();

        return sandboxRepository.findByOwner_Id(currentUser.getId());
    }

    // Get a sandbox only if it belongs to the logged-in user
    public Sandbox getSandboxById(Long id) {

        User currentUser = getCurrentUser();

        return sandboxRepository
                .findByIdAndOwner_Id(id, currentUser.getId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Sandbox not found"));
    }

    // Create a sandbox and automatically assign its owner
    public Sandbox createSandbox(Sandbox sandbox) {

        User currentUser = getCurrentUser();

        validateSandbox(sandbox);

        sandbox.setOwner(currentUser);

        return sandboxRepository.save(sandbox);
    }

    // Update only the logged-in user's sandbox
    public Sandbox updateSandbox(Long id, Sandbox updatedSandbox) {

        Sandbox existingSandbox = getSandboxById(id);

        validateSandbox(updatedSandbox);

        existingSandbox.setName(updatedSandbox.getName());

        existingSandbox.setTargetBaseUrl(
                updatedSandbox.getTargetBaseUrl());

        existingSandbox.setEnabled(updatedSandbox.isEnabled());

        existingSandbox.setLatencyMs(
                updatedSandbox.getLatencyMs());

        existingSandbox.setFailureRate(
                updatedSandbox.getFailureRate());

        existingSandbox.setTimeoutMs(
                updatedSandbox.getTimeoutMs());

        return sandboxRepository.save(existingSandbox);
    }

    // Delete only the logged-in user's sandbox
    public void deleteSandbox(Long id) {

        Sandbox sandbox = getSandboxById(id);

        sandboxRepository.delete(sandbox);
    }

    // Identify the currently authenticated user
    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().equals("anonymousUser")) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required");
        }

        return userRepository
                .findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Authenticated user not found"));
    }

    // Existing sandbox validation logic
    private void validateSandbox(Sandbox sandbox) {

        if (sandbox.getName() == null
                || sandbox.getName().isBlank()) {

            throw new IllegalArgumentException(
                    "Sandbox name is required");
        }

        if (sandbox.getTargetBaseUrl() == null
                || sandbox.getTargetBaseUrl().isBlank()) {

            throw new IllegalArgumentException(
                    "Target API URL is required");
        }

        targetUrlValidator.validate(
                sandbox.getTargetBaseUrl().trim());

        if (sandbox.getLatencyMs() == null
                || sandbox.getLatencyMs() < 0
                || sandbox.getLatencyMs() > 60000) {

            throw new IllegalArgumentException(
                    "Latency must be between 0 and 60000 ms");
        }

        if (sandbox.getFailureRate() == null
                || sandbox.getFailureRate() < 0
                || sandbox.getFailureRate() > 100) {

            throw new IllegalArgumentException(
                    "Failure rate must be between 0 and 100");
        }

        if (sandbox.getTimeoutMs() == null
                || sandbox.getTimeoutMs() < 0
                || sandbox.getTimeoutMs() > 60000) {

            throw new IllegalArgumentException(
                    "Timeout must be between 0 and 60000 ms");
        }
    }
}
