package com.chaossandbox.service;

import com.chaossandbox.entity.TrafficLog;
import com.chaossandbox.entity.User;
import com.chaossandbox.repository.TrafficLogRepository;
import com.chaossandbox.repository.UserRepository;
import com.chaossandbox.sse.TrafficEventService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
@Transactional
public class TrafficLogService {

    private final TrafficLogRepository trafficLogRepository;
    private final UserRepository userRepository;
    private final SandboxService sandboxService;
    private final TrafficEventService trafficEventService;

    public TrafficLogService(
            TrafficLogRepository trafficLogRepository,
            UserRepository userRepository,
            SandboxService sandboxService,
            TrafficEventService trafficEventService) {

        this.trafficLogRepository = trafficLogRepository;
        this.userRepository = userRepository;
        this.sandboxService = sandboxService;
        this.trafficEventService = trafficEventService;
    }

    public TrafficLog saveTrafficLog(TrafficLog trafficLog) {

        TrafficLog savedLog = trafficLogRepository.save(trafficLog);

        if (savedLog.getSandbox() != null
                && savedLog.getSandbox().getOwner() != null) {

            Long ownerId = savedLog.getSandbox().getOwner().getId();

            Map<String, Object> eventData = Map.of(
                    "id", savedLog.getId(),
                    "sandboxId", savedLog.getSandbox().getId(),
                    "sandboxName", savedLog.getSandbox().getName(),
                    "method", savedLog.getMethod(),
                    "path", savedLog.getRequestPath(),
                    "status", savedLog.getResponseStatus() == null
                            ? 0 : savedLog.getResponseStatus(),
                    "latencyMs", savedLog.getLatencyMs() == null
                            ? 0L : savedLog.getLatencyMs(),
                    "successful", Boolean.TRUE.equals(
                            savedLog.getSuccessful()),
                    "createdAt", savedLog.getCreatedAt().toString()
            );

            trafficEventService.publish(
                    ownerId,
                    "traffic-update",
                    eventData
            );
        }

        return savedLog;
    }

    @Transactional(readOnly = true)
    public List<TrafficLog> getAllTrafficLogs() {

        User currentUser = getCurrentUser();

        return trafficLogRepository
                .findBySandbox_Owner_IdOrderByCreatedAtDesc(
                        currentUser.getId());
    }

    @Transactional(readOnly = true)
    public List<TrafficLog> getLogsBySandbox(Long sandboxId) {

        sandboxService.getSandboxById(sandboxId);

        User currentUser = getCurrentUser();

        return trafficLogRepository
                .findBySandbox_IdAndSandbox_Owner_IdOrderByCreatedAtDesc(
                        sandboxId,
                        currentUser.getId());
    }

    @Transactional(readOnly = true)
    public List<TrafficLog> getLogsByMethod(String method) {

        User currentUser = getCurrentUser();

        return trafficLogRepository
                .findByMethodAndSandbox_Owner_IdOrderByCreatedAtDesc(
                        method.toUpperCase(),
                        currentUser.getId());
    }

    @Transactional(readOnly = true)
    public long getSuccessfulRequestCount() {

        User currentUser = getCurrentUser();

        return trafficLogRepository
                .countBySuccessfulAndSandbox_Owner_Id(
                        true,
                        currentUser.getId());
    }

    @Transactional(readOnly = true)
    public long getFailedRequestCount() {

        User currentUser = getCurrentUser();

        return trafficLogRepository
                .countBySuccessfulAndSandbox_Owner_Id(
                        false,
                        currentUser.getId());
    }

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
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"));
    }
}
