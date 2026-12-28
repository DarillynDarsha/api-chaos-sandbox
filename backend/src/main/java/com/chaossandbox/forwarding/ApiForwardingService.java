package com.chaossandbox.forwarding;

import com.chaossandbox.chaos.ChaosEngineService;
import com.chaossandbox.config.WebClientConfig;
import com.chaossandbox.entity.Sandbox;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriUtils;

import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class ApiForwardingService {

    private final WebClientConfig webClientConfig;
    private final ValidatedDnsResolver dnsResolver;
    private final TargetUrlValidator targetUrlValidator;
    private final ChaosEngineService chaosEngineService;

    public ApiForwardingService(
            WebClientConfig webClientConfig,
            ValidatedDnsResolver dnsResolver,
            TargetUrlValidator targetUrlValidator,
            ChaosEngineService chaosEngineService) {

        this.webClientConfig = webClientConfig;
        this.dnsResolver = dnsResolver;
        this.targetUrlValidator = targetUrlValidator;
        this.chaosEngineService = chaosEngineService;
    }

    public Mono<ResponseEntity<String>> forwardRequest(
            Sandbox sandbox,
            HttpMethod method,
            String path,
            Map<String, String> headers,
            String requestBody) {

        long startTime = System.nanoTime();

        Mono<ForwardingTarget> targetMono =
                Mono.fromCallable(() -> {

                    // Validate requested API path.
                    validatePath(path);

                    String baseUrl = sandbox.getTargetBaseUrl()
                            .trim()
                            .replaceAll("/+$", "");

                    // Validate target URL before forwarding.
                    targetUrlValidator.validate(baseUrl);

                    String targetUrl = baseUrl
                            + "/"
                            + path.replaceAll("^/+", "");

                    URI targetUri = URI.create(targetUrl);

                    String hostname = targetUri.getHost();

                    if (hostname == null || hostname.isBlank()) {
                        throw new IllegalArgumentException(
                                "Invalid target hostname");
                    }

                    // Resolve and validate DNS addresses.
                    List<InetAddress> addresses =
                            dnsResolver.resolve(hostname);

                    if (addresses == null || addresses.isEmpty()) {
                        throw new IllegalArgumentException(
                                "No valid DNS addresses found");
                    }

                    // Create WebClient using validated DNS addresses.
                    WebClient pinnedClient =
                            webClientConfig.createPinnedWebClient(
                                    hostname,
                                    addresses
                            );

                    return new ForwardingTarget(
                            pinnedClient,
                            targetUrl
                    );

                }).subscribeOn(Schedulers.boundedElastic());

        Mono<ResponseEntity<String>> completeRequest =
                targetMono.flatMap(target -> {

                    WebClient.RequestBodySpec requestSpec =
                            target.webClient()
                                    .method(method)
                                    .uri(target.targetUrl());

                    // Forward permitted request headers.
                    requestSpec.headers(httpHeaders -> {

                        if (headers != null) {

                            headers.forEach((key, value) -> {

                                if (key != null
                                        && value != null
                                        && !isRestrictedHeader(key)) {

                                    httpHeaders.set(key, value);
                                }
                            });
                        }
                    });

                    Mono<ResponseEntity<String>> responseMono;

                    // Forward request body for applicable methods.
                    if (requestBody != null
                            && !requestBody.isEmpty()
                            && method != HttpMethod.GET
                            && method != HttpMethod.HEAD) {

                        responseMono = requestSpec
                                .bodyValue(requestBody)
                                .exchangeToMono(response ->
                                        response.bodyToMono(String.class)
                                                .defaultIfEmpty("")
                                                .map(body ->
                                                        buildResponse(
                                                                response.statusCode(),
                                                                response.headers()
                                                                        .asHttpHeaders(),
                                                                body
                                                        )
                                                )
                                );

                    } else {

                        responseMono = requestSpec
                                .exchangeToMono(response ->
                                        response.bodyToMono(String.class)
                                                .defaultIfEmpty("")
                                                .map(body ->
                                                        buildResponse(
                                                                response.statusCode(),
                                                                response.headers()
                                                                        .asHttpHeaders(),
                                                                body
                                                        )
                                                )
                                );
                    }

                    // Apply Chaos Engine.
                    return chaosEngineService
                            .applyChaos(sandbox)
                            .then(responseMono);
                });

        // Apply configured timeout.
        int timeoutMs = sandbox.getTimeoutMs() == null
                ? 0
                : sandbox.getTimeoutMs();

        if (timeoutMs > 0) {

            completeRequest = completeRequest.timeout(
                    Duration.ofMillis(timeoutMs),
                    Mono.error(new ResponseStatusException(
                            HttpStatus.GATEWAY_TIMEOUT,
                            "Chaos Engine: Simulated API timeout"
                    ))
            );
        }

        // Log successful forwarding latency.
        return completeRequest
                .doOnSuccess(response -> {

                    if (response != null) {

                        long latency =
                                (System.nanoTime() - startTime)
                                        / 1_000_000;

                        System.out.println(
                                "API Forwarded | Status: "
                                        + response.getStatusCode()
                                        + " | Latency: "
                                        + latency + " ms"
                        );
                    }
                });
    }

    private ResponseEntity<String> buildResponse(
            HttpStatusCode status,
            HttpHeaders originalHeaders,
            String body) {

        HttpHeaders responseHeaders = new HttpHeaders();

        originalHeaders.forEach((key, value) -> {

            if (!isRestrictedHeader(key)) {
                responseHeaders.put(key, value);
            }
        });

        return ResponseEntity
                .status(status)
                .headers(responseHeaders)
                .body(body);
    }

    private void validatePath(String path) {

        if (path == null || path.isBlank()) {

            throw new IllegalArgumentException(
                    "Request path cannot be empty");
        }

        URI uri;

        try {

            uri = URI.create(path);

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "Invalid request path");
        }

        if (uri.isAbsolute()
                || uri.getHost() != null
                || uri.getRawFragment() != null
                || path.startsWith("//")
                || path.contains("\\")) {

            throw new IllegalArgumentException(
                    "Only relative API paths are allowed");
        }

        String rawPath = uri.getRawPath();

        if (rawPath == null) {
            rawPath = "";
        }

        String decodedPath = UriUtils.decode(
                rawPath,
                StandardCharsets.UTF_8
        );

        for (String segment : decodedPath.split("/")) {

            if (segment.equals("..") || segment.equals(".")) {

                throw new IllegalArgumentException(
                        "Path traversal is not allowed");
            }
        }
    }

    private boolean isRestrictedHeader(String header) {

        return header.equalsIgnoreCase("Host")
                || header.equalsIgnoreCase("Content-Length")
                || header.equalsIgnoreCase("Connection")
                || header.equalsIgnoreCase("Transfer-Encoding")
                || header.equalsIgnoreCase("Keep-Alive")
                || header.equalsIgnoreCase("Upgrade")
                || header.equalsIgnoreCase("TE")
                || header.equalsIgnoreCase("Trailer")
                || header.equalsIgnoreCase("Proxy-Authorization")
                || header.equalsIgnoreCase("Proxy-Authenticate");
    }

    private record ForwardingTarget(
            WebClient webClient,
            String targetUrl) {
    }
}
