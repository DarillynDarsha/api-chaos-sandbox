package com.chaossandbox.controller;

import com.chaossandbox.entity.RegressionTestResult;
import com.chaossandbox.entity.RegressionTestRun;
import com.chaossandbox.repository.RegressionTestRunRepository;
import com.chaossandbox.service.SandboxService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sandboxes/{sandboxId}/regression-history")
public class RegressionHistoryController {

    private final RegressionTestRunRepository regressionTestRunRepository;
    private final SandboxService sandboxService;

    public RegressionHistoryController(
            RegressionTestRunRepository regressionTestRunRepository,
            SandboxService sandboxService) {

        this.regressionTestRunRepository = regressionTestRunRepository;
        this.sandboxService = sandboxService;
    }

    // Get all regression runs for an owned sandbox
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getRegressionHistory(
            @PathVariable Long sandboxId) {

        // Verify ownership
        sandboxService.getSandboxById(sandboxId);

        List<RegressionTestRun> runs =
                regressionTestRunRepository
                        .findBySandbox_IdOrderByExecutedAtDesc(sandboxId);

        List<Map<String, Object>> history = new ArrayList<>();

        for (RegressionTestRun run : runs) {

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("id", run.getId());
            item.put("sandboxId", sandboxId);
            item.put("totalContracts", run.getTotalContracts());
            item.put("passedContracts", run.getPassedContracts());
            item.put("failedContracts", run.getFailedContracts());
            item.put("passPercentage", run.getPassPercentage());
            item.put("overallResult", run.getOverallResult());
            item.put("executedAt", run.getExecutedAt());

            history.add(item);
        }

        return ResponseEntity.ok(history);
    }

    // Get one regression run with saved contract results
    @GetMapping("/{runId}")
    public ResponseEntity<Map<String, Object>> getRegressionRunDetails(
            @PathVariable Long sandboxId,
            @PathVariable Long runId) {

        // Verify ownership before accessing regression history
        sandboxService.getSandboxById(sandboxId);

        RegressionTestRun run =
                regressionTestRunRepository
                        .findByIdAndSandbox_Id(runId, sandboxId)
                        .orElseThrow(() ->
                                new org.springframework.web.server.ResponseStatusException(
                                        org.springframework.http.HttpStatus.NOT_FOUND,
                                        "Regression test run not found"
                                )
                        );

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("id", run.getId());
        response.put("sandboxId", sandboxId);
        response.put("totalContracts", run.getTotalContracts());
        response.put("passedContracts", run.getPassedContracts());
        response.put("failedContracts", run.getFailedContracts());
        response.put("passPercentage", run.getPassPercentage());
        response.put("overallResult", run.getOverallResult());
        response.put("executedAt", run.getExecutedAt());

        List<Map<String, Object>> results = new ArrayList<>();

        for (RegressionTestResult result : run.getResults()) {

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("id", result.getId());
            item.put("contractId", result.getContractId());
            item.put("contractName", result.getContractName());
            item.put("endpoint", result.getEndpoint());
            item.put("method", result.getMethod());
            item.put("expectedStatus", result.getExpectedStatus());
            item.put("actualStatus", result.getActualStatus());

            item.put("statusPassed", result.isStatusPassed());
            item.put("schemaPassed", result.isSchemaPassed());
            item.put("passed", result.isPassed());

            item.put("result", result.getResult());
            item.put("latencyMs", result.getLatencyMs());
            item.put("responseBody", result.getResponseBody());
            item.put("validationErrors", result.getValidationErrors());

            results.add(item);
        }

        response.put("results", results);

        return ResponseEntity.ok(response);
    }
}
