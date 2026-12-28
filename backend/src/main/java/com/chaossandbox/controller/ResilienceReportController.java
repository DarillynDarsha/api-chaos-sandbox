package com.chaossandbox.controller;

import com.chaossandbox.entity.TrafficLog;
import com.chaossandbox.service.SandboxService;
import com.chaossandbox.service.TrafficLogService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sandboxes")
public class ResilienceReportController {

    private final SandboxService sandboxService;
    private final TrafficLogService trafficLogService;

    public ResilienceReportController(
            SandboxService sandboxService,
            TrafficLogService trafficLogService) {

        this.sandboxService = sandboxService;
        this.trafficLogService = trafficLogService;
    }

    @GetMapping("/{sandboxId}/resilience-report")
    public ResponseEntity<Map<String, Object>> getResilienceReport(
            @PathVariable Long sandboxId) {

        // Verify sandbox exists
        sandboxService.getSandboxById(sandboxId);

        // Get traffic logs for this sandbox
        List<TrafficLog> logs =
                trafficLogService.getLogsBySandbox(sandboxId);

        long totalRequests = logs.size();

        long successfulRequests = logs.stream()
                .filter(log -> Boolean.TRUE.equals(log.getSuccessful()))
                .count();

        long failedRequests = logs.stream()
                .filter(log -> Boolean.FALSE.equals(log.getSuccessful()))
                .count();

        // Calculate average latency
        double averageLatency = logs.isEmpty()
                ? 0.0
                : logs.stream()
                        .filter(log -> log.getLatencyMs() != null)
                        .mapToLong(TrafficLog::getLatencyMs)
                        .average()
                        .orElse(0.0);

        // Identify simulated chaos events
        long chaosTimeouts = logs.stream()
                .filter(log -> log.getErrorMessage() != null
                        && log.getErrorMessage().contains(
                                "Simulated API timeout"))
                .count();

        long chaosFailures = logs.stream()
                .filter(log -> log.getErrorMessage() != null
                        && log.getErrorMessage().contains(
                                "Simulated API failure"))
                .count();

        // Calculate reliability percentage
        double reliabilityPercentage = totalRequests == 0
                ? 0.0
                : (successfulRequests * 100.0) / totalRequests;

        // Build report response
        Map<String, Object> report = new LinkedHashMap<>();

        report.put("sandboxId", sandboxId);
        report.put("totalRequests", totalRequests);
        report.put("successfulRequests", successfulRequests);
        report.put("failedRequests", failedRequests);
        report.put("averageLatencyMs", Math.round(averageLatency));
        report.put("chaosTimeouts", chaosTimeouts);
        report.put("chaosFailures", chaosFailures);
        report.put("reliabilityPercentage",
                Math.round(reliabilityPercentage * 100.0) / 100.0);

        report.put("overallStatus",
                reliabilityPercentage >= 95
                        ? "HEALTHY"
                        : reliabilityPercentage >= 70
                                ? "DEGRADED"
                                : "UNHEALTHY");

        return ResponseEntity.ok(report);
    }
}
