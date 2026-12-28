package com.chaossandbox.controller;

import com.chaossandbox.dto.ProxyRequest;
import com.chaossandbox.entity.Sandbox;
import com.chaossandbox.entity.TrafficLog;
import com.chaossandbox.forwarding.ApiForwardingService;
import com.chaossandbox.service.SandboxService;
import com.chaossandbox.service.TrafficLogService;

import jakarta.validation.Valid;

import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Locale;

@RestController
@RequestMapping("/api/sandboxes")
public class ProxyController {

    private final SandboxService sandboxService;
    private final ApiForwardingService forwardingService;
    private final TrafficLogService trafficLogService;

    public ProxyController(
            SandboxService sandboxService,
            ApiForwardingService forwardingService,
            TrafficLogService trafficLogService) {

        this.sandboxService = sandboxService;
        this.forwardingService = forwardingService;
        this.trafficLogService = trafficLogService;
    }

    @PostMapping("/{id}/proxy")
    public Mono<ResponseEntity<String>> proxyRequest(
            @PathVariable Long id,
            @Valid @RequestBody ProxyRequest proxyRequest) {

        Sandbox sandbox = sandboxService.getSandboxById(id);

        if (!sandbox.isEnabled()) {
            return Mono.just(
                    ResponseEntity.status(503)
                            .body("Sandbox is currently disabled"));
        }

        HttpMethod method;

        try {
            method = HttpMethod.valueOf(
                    proxyRequest.getMethod().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return Mono.just(
                    ResponseEntity.badRequest()
                            .body("Unsupported HTTP method"));
        }

        long startTime = System.nanoTime();

        return forwardingService.forwardRequest(
                        sandbox,
                        method,
                        proxyRequest.getPath(),
                        proxyRequest.getHeaders(),
                        proxyRequest.getBody()
                )
                .flatMap(response -> {

                    TrafficLog log = createTrafficLog(
                            sandbox,
                            proxyRequest,
                            response.getStatusCode().value(),
                            response.getHeaders().toString(),
                            response.getBody(),
                            (System.nanoTime() - startTime) / 1_000_000,
                            response.getStatusCode().is2xxSuccessful()
                                    || response.getStatusCode().is3xxRedirection(),
                            null
                    );

                    return Mono.fromRunnable(
                                    () -> trafficLogService.saveTrafficLog(log))
                            .subscribeOn(Schedulers.boundedElastic())
                            .thenReturn(response);
                })
                .onErrorResume(exception -> {

                    int statusCode = resolveStatusCode(exception);

                    TrafficLog log = createTrafficLog(
                            sandbox,
                            proxyRequest,
                            statusCode,
                            null,
                            null,
                            (System.nanoTime() - startTime) / 1_000_000,
                            false,
                            exception.getMessage()
                    );

                    return Mono.fromRunnable(
                                    () -> trafficLogService.saveTrafficLog(log))
                            .subscribeOn(Schedulers.boundedElastic())
                            .then(Mono.error(exception));
                });
    }

    private int resolveStatusCode(Throwable exception) {

        if (exception instanceof ResponseStatusException responseException) {
            return responseException.getStatusCode().value();
        }

        if (exception instanceof WebClientResponseException responseException) {
            return responseException.getStatusCode().value();
        }

        return 500;
    }

    private TrafficLog createTrafficLog(
            Sandbox sandbox,
            ProxyRequest request,
            int status,
            String responseHeaders,
            String responseBody,
            long latency,
            boolean successful,
            String errorMessage) {

        TrafficLog log = new TrafficLog();

        log.setSandbox(sandbox);
        log.setMethod(request.getMethod().toUpperCase(Locale.ROOT));
        log.setRequestPath(request.getPath());

        log.setRequestHeaders(
                request.getHeaders() == null
                        ? "{}"
                        : request.getHeaders().toString()
        );

        log.setRequestBody(request.getBody());
        log.setResponseStatus(status);
        log.setResponseHeaders(responseHeaders);
        log.setResponseBody(responseBody);
        log.setLatencyMs(latency);
        log.setSuccessful(successful);
        log.setErrorMessage(errorMessage);

        return log;
    }
}
