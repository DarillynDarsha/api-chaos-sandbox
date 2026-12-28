package com.chaossandbox.service;

import com.chaossandbox.entity.ApiContract;
import com.chaossandbox.entity.Sandbox;
import com.chaossandbox.entity.TrafficLog;
import com.chaossandbox.entity.RegressionTestRun;
import com.chaossandbox.entity.RegressionTestResult;

import com.chaossandbox.forwarding.ApiForwardingService;
import com.chaossandbox.repository.RegressionTestRunRepository;

import com.networknt.schema.InputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;

import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeoutException;

@Service
public class ContractValidationService {

    private final ApiContractService apiContractService;
    private final SandboxService sandboxService;
    private final ApiForwardingService forwardingService;
    private final TrafficLogService trafficLogService;
    private final RegressionTestRunRepository regressionTestRunRepository;

    public ContractValidationService(
            ApiContractService apiContractService,
            SandboxService sandboxService,
            ApiForwardingService forwardingService,
            TrafficLogService trafficLogService,
            RegressionTestRunRepository regressionTestRunRepository) {

        this.apiContractService = apiContractService;
        this.sandboxService = sandboxService;
        this.forwardingService = forwardingService;
        this.trafficLogService = trafficLogService;
        this.regressionTestRunRepository = regressionTestRunRepository;
    }

    @Transactional
    public Map<String, Object> validateContract(
            Long sandboxId,
            Long contractId) {

        ApiContract contract =
                apiContractService.getContract(sandboxId, contractId);

        Sandbox sandbox =
                sandboxService.getSandboxById(sandboxId);

        if (!sandbox.isEnabled()) {
            throw new IllegalStateException(
                    "Sandbox is currently disabled");
        }

        if (!contract.isEnabled()) {
            throw new IllegalStateException(
                    "This API contract is disabled");
        }

        HttpMethod method;

        try {
            method = HttpMethod.valueOf(
                    contract.getMethod().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Unsupported HTTP method in contract");
        }

        long startTime = System.nanoTime();

        int actualStatus;
        String responseBody;

        try {

            ResponseEntity<String> response =
                    forwardingService.forwardRequest(
                            sandbox,
                            method,
                            contract.getEndpointPath(),
                            Map.of(),
                            null
                    ).block();

            if (response == null) {
                throw new IllegalStateException(
                        "No response received from target API");
            }

            actualStatus = response.getStatusCode().value();
            responseBody = response.getBody();

        } catch (Exception exception) {

            long latency =
                    (System.nanoTime() - startTime) / 1_000_000;

            Throwable rootCause = getRootCause(exception);

            int failureStatus = resolveFailureStatus(exception);

            String errorMessage = resolveErrorMessage(
                    exception,
                    rootCause
            );

            saveTrafficLog(
                    sandbox,
                    contract,
                    failureStatus,
                    null,
                    latency,
                    false,
                    errorMessage
            );

            Map<String, Object> result = new LinkedHashMap<>();

            result.put("contractId", contractId);
            result.put("contractName", contract.getName());
            result.put("endpoint", contract.getEndpointPath());
            result.put("method", contract.getMethod());

            result.put("expectedStatus", contract.getExpectedStatus());
            result.put("actualStatus", failureStatus);

            result.put("statusPassed", false);
            result.put("schemaPassed", false);

            result.put("passed", false);
            result.put("result", "FAIL");

            result.put("latencyMs", latency);
            result.put("responseBody", null);

            result.put("message", "API request failed");
            result.put("error", errorMessage);

            result.put(
                    "validationErrors",
                    List.of(errorMessage)
            );

            return result;
        }

        long latency =
                (System.nanoTime() - startTime) / 1_000_000;

        List<String> validationErrors = new ArrayList<>();

        boolean statusPassed =
                actualStatus == contract.getExpectedStatus();

        if (!statusPassed) {
            validationErrors.add(
                    "Expected HTTP status "
                            + contract.getExpectedStatus()
                            + " but received "
                            + actualStatus
            );
        }

        boolean schemaPassed = false;

        if (responseBody == null || responseBody.isBlank()) {

            validationErrors.add(
                    "API returned an empty response body");

        } else {

            try {

                SchemaRegistry registry =
                        SchemaRegistry.withDefaultDialect(
                                SpecificationVersion.DRAFT_2020_12
                        );

                Schema schema = registry.getSchema(
                        contract.getSchemaJson(),
                        InputFormat.JSON
                );

                List<com.networknt.schema.Error> schemaErrors =
                        schema.validate(
                                responseBody,
                                InputFormat.JSON
                        );

                schemaPassed = schemaErrors.isEmpty();

                for (com.networknt.schema.Error error : schemaErrors) {
                    validationErrors.add(error.toString());
                }

            } catch (Exception exception) {

                validationErrors.add(
                        "Schema validation error: "
                                + exception.getMessage()
                );
            }
        }

        boolean passed = statusPassed && schemaPassed;

        saveTrafficLog(
                sandbox,
                contract,
                actualStatus,
                responseBody,
                latency,
                actualStatus >= 200 && actualStatus < 400,
                null
        );

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("contractId", contractId);
        result.put("contractName", contract.getName());
        result.put("endpoint", contract.getEndpointPath());
        result.put("method", contract.getMethod());

        result.put("expectedStatus", contract.getExpectedStatus());
        result.put("actualStatus", actualStatus);

        result.put("statusPassed", statusPassed);
        result.put("schemaPassed", schemaPassed);

        result.put("passed", passed);

        result.put("result", passed ? "PASS" : "FAIL");

        result.put("latencyMs", latency);
        result.put("responseBody", responseBody);
        result.put("validationErrors", validationErrors);

        return result;
    }

    // Run all enabled contracts and save regression history

    @Transactional
    public Map<String, Object> validateAllContracts(Long sandboxId) {

        Sandbox sandbox = sandboxService.getSandboxById(sandboxId);

        if (!sandbox.isEnabled()) {
            throw new IllegalStateException(
                    "Sandbox is currently disabled");
        }

        List<ApiContract> enabledContracts =
                apiContractService.getEnabledContracts(sandboxId);

        List<Map<String, Object>> results = new ArrayList<>();

        int passedCount = 0;
        int failedCount = 0;

        for (ApiContract contract : enabledContracts) {

            Map<String, Object> result =
                    validateContract(sandboxId, contract.getId());

            results.add(result);

            if (Boolean.TRUE.equals(result.get("passed"))) {
                passedCount++;
            } else {
                failedCount++;
            }
        }

        int totalCount = enabledContracts.size();

        double passPercentage = totalCount == 0
                ? 0.0
                : Math.round((passedCount * 10000.0) / totalCount) / 100.0;

        String overallResult = totalCount == 0
                ? "NO_CONTRACTS"
                : failedCount == 0 ? "PASS" : "FAIL";

        Map<String, Object> summary = new LinkedHashMap<>();

        summary.put("sandboxId", sandboxId);
        summary.put("totalContracts", totalCount);
        summary.put("passedContracts", passedCount);
        summary.put("failedContracts", failedCount);
        summary.put("passPercentage", passPercentage);
        summary.put("overallResult", overallResult);
        summary.put("results", results);

        // Create regression run

        RegressionTestRun testRun = new RegressionTestRun();

        testRun.setSandbox(sandbox);
        testRun.setTotalContracts(totalCount);
        testRun.setPassedContracts(passedCount);
        testRun.setFailedContracts(failedCount);
        testRun.setPassPercentage(passPercentage);
        testRun.setOverallResult(overallResult);

        // Save individual contract snapshots

        for (Map<String, Object> item : results) {

            RegressionTestResult savedResult =
                    new RegressionTestResult();

            savedResult.setContractId(
                    ((Number) item.get("contractId")).longValue()
            );

            savedResult.setContractName(
                    String.valueOf(item.get("contractName"))
            );

            savedResult.setEndpoint(
                    String.valueOf(item.get("endpoint"))
            );

            savedResult.setMethod(
                    String.valueOf(item.get("method"))
            );

            savedResult.setExpectedStatus(
                    ((Number) item.get("expectedStatus")).intValue()
            );

            savedResult.setActualStatus(
                    ((Number) item.get("actualStatus")).intValue()
            );

            savedResult.setStatusPassed(
                    Boolean.TRUE.equals(item.get("statusPassed"))
            );

            savedResult.setSchemaPassed(
                    Boolean.TRUE.equals(item.get("schemaPassed"))
            );

            savedResult.setPassed(
                    Boolean.TRUE.equals(item.get("passed"))
            );

            savedResult.setResult(
                    String.valueOf(item.get("result"))
            );

            savedResult.setLatencyMs(
                    ((Number) item.get("latencyMs")).longValue()
            );

            savedResult.setResponseBody(
                    (String) item.get("responseBody")
            );

            Object errors = item.get("validationErrors");

            savedResult.setValidationErrors(
                    errors instanceof List<?> errorList
                            ? String.join(
                                    "\n",
                                    errorList.stream()
                                            .map(String::valueOf)
                                            .toList()
                            )
                            : ""
            );

            testRun.addResult(savedResult);
        }

        regressionTestRunRepository.save(testRun);

        return summary;
    }

    // Resolve actual HTTP status from the exception

    private int resolveFailureStatus(Exception exception) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof ResponseStatusException responseException) {
                return responseException.getStatusCode().value();
            }

            if (current instanceof WebClientResponseException responseException) {
                return responseException.getStatusCode().value();
            }

            current = current.getCause();
        }

        Throwable rootCause = getRootCause(exception);

        if (isTimeoutException(exception)
                || isTimeoutException(rootCause)) {
            return 504;
        }

        return 502;
    }

    // Identify timeout exceptions

    private boolean isTimeoutException(Throwable exception) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof TimeoutException) {
                return true;
            }

            String className = current.getClass().getSimpleName();

            if (className.contains("Timeout")) {
                return true;
            }

            current = current.getCause();
        }

        return false;
    }

    // Find the deepest underlying exception

    private Throwable getRootCause(Throwable exception) {

        Throwable current = exception;

        while (current.getCause() != null
                && current.getCause() != current) {

            current = current.getCause();
        }

        return current;
    }

    // Generate a meaningful error message

    private String resolveErrorMessage(
            Exception exception,
            Throwable rootCause) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof ResponseStatusException responseException) {

                return responseException.getReason() != null
                        ? responseException.getReason()
                        : responseException.getMessage();
            }

            if (current instanceof WebClientResponseException responseException) {

                return "Target API returned HTTP "
                        + responseException.getStatusCode().value();
            }

            current = current.getCause();
        }

        if (isTimeoutException(exception)) {
            return "API request timed out";
        }

        String message = rootCause.getMessage();

        if (message == null || message.isBlank()) {
            return "Unable to connect to target API";
        }

        return message;
    }

    // Save API traffic log

    private void saveTrafficLog(
            Sandbox sandbox,
            ApiContract contract,
            int status,
            String responseBody,
            long latency,
            boolean successful,
            String errorMessage) {

        TrafficLog log = new TrafficLog();

        log.setSandbox(sandbox);
        log.setMethod(contract.getMethod());
        log.setRequestPath(contract.getEndpointPath());
        log.setRequestHeaders("{}");
        log.setRequestBody(null);
        log.setResponseStatus(status);
        log.setResponseHeaders(null);
        log.setResponseBody(responseBody);
        log.setLatencyMs(latency);
        log.setSuccessful(successful);
        log.setErrorMessage(errorMessage);

        trafficLogService.saveTrafficLog(log);
    }
}
