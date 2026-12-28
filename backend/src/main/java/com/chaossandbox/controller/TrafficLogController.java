package com.chaossandbox.controller;

import com.chaossandbox.entity.TrafficLog;
import com.chaossandbox.service.TrafficLogService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/traffic")
public class TrafficLogController {

    private final TrafficLogService trafficLogService;

    public TrafficLogController(TrafficLogService trafficLogService) {
        this.trafficLogService = trafficLogService;
    }

    // Get all traffic logs
    @GetMapping
    public ResponseEntity<List<TrafficLog>> getAllTrafficLogs() {
        return ResponseEntity.ok(
                trafficLogService.getAllTrafficLogs()
        );
    }

    // Get logs belonging to a particular sandbox
    @GetMapping("/sandbox/{sandboxId}")
    public ResponseEntity<List<TrafficLog>> getLogsBySandbox(
            @PathVariable Long sandboxId) {

        return ResponseEntity.ok(
                trafficLogService.getLogsBySandbox(sandboxId)
        );
    }

    // Filter logs by HTTP method
    @GetMapping("/method/{method}")
    public ResponseEntity<List<TrafficLog>> getLogsByMethod(
            @PathVariable String method) {

        return ResponseEntity.ok(
                trafficLogService.getLogsByMethod(method)
        );
    }

    // Get successful request count
    @GetMapping("/stats/success")
    public ResponseEntity<Long> getSuccessfulRequestCount() {
        return ResponseEntity.ok(
                trafficLogService.getSuccessfulRequestCount()
        );
    }

    // Get failed request count
    @GetMapping("/stats/failed")
    public ResponseEntity<Long> getFailedRequestCount() {
        return ResponseEntity.ok(
                trafficLogService.getFailedRequestCount()
        );
    }
}
