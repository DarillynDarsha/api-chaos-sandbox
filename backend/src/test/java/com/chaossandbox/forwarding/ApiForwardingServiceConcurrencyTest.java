package com.chaossandbox.forwarding;

import com.chaossandbox.chaos.ChaosEngineService;
import com.chaossandbox.config.WebClientConfig;
import com.chaossandbox.entity.Sandbox;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import reactor.core.publisher.Mono;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApiForwardingServiceConcurrencyTest {

    private static final int CONCURRENT_REQUESTS = 20;

    @Mock
    private ValidatedDnsResolver dnsResolver;

    @Mock
    private TargetUrlValidator targetUrlValidator;

    @Mock
    private ChaosEngineService chaosEngineService;

    private ApiForwardingService forwardingService;

    private HttpServer mockServer;

    private ExecutorService serverExecutor;

    private ExecutorService clientExecutor;

    private CountDownLatch requestsEntered;

    private CountDownLatch releaseRequests;

    private final Set<String> receivedPaths =
            ConcurrentHashMap.newKeySet();

    @BeforeEach
    void setUp() throws IOException {

        WebClientConfig webClientConfig =
                new WebClientConfig();

        forwardingService = new ApiForwardingService(
                webClientConfig,
                dnsResolver,
                targetUrlValidator,
                chaosEngineService
        );

        requestsEntered =
                new CountDownLatch(CONCURRENT_REQUESTS);

        releaseRequests = new CountDownLatch(1);

        serverExecutor =
                Executors.newFixedThreadPool(CONCURRENT_REQUESTS);

        clientExecutor =
                Executors.newFixedThreadPool(CONCURRENT_REQUESTS);

        mockServer = HttpServer.create(
                new InetSocketAddress(
                        InetAddress.getByName("127.0.0.1"),
                        0
                ),
                0
        );

        mockServer.setExecutor(serverExecutor);

        mockServer.createContext("/", exchange -> {

            String path =
                    exchange.getRequestURI().getPath();

            receivedPaths.add(path);

            requestsEntered.countDown();

            try {

                // Keep requests active until all 20 arrive.
                if (!releaseRequests.await(10, TimeUnit.SECONDS)) {

                    exchange.sendResponseHeaders(503, -1);
                    return;
                }

                String responseBody = "served:" + path;

                byte[] responseBytes =
                        responseBody.getBytes(StandardCharsets.UTF_8);

                exchange.getResponseHeaders().set(
                        "Content-Type",
                        "text/plain"
                );

                exchange.sendResponseHeaders(
                        200,
                        responseBytes.length
                );

                exchange.getResponseBody().write(responseBytes);

            } catch (InterruptedException exception) {

                Thread.currentThread().interrupt();

            } finally {

                exchange.close();
            }
        });

        mockServer.start();

        InetAddress loopback =
                InetAddress.getByName("127.0.0.1");

        // Test-only DNS pinning to the local mock server.
        when(dnsResolver.resolve("localhost"))
                .thenReturn(List.of(loopback));

        // Disable chaos effects for deterministic testing.
        when(chaosEngineService.applyChaos(any(Sandbox.class)))
                .thenReturn(Mono.empty());
    }

    @AfterEach
    void tearDown() {

        // Release any requests still waiting.
        releaseRequests.countDown();

        if (mockServer != null) {
            mockServer.stop(0);
        }

        if (clientExecutor != null) {
            clientExecutor.shutdownNow();
        }

        if (serverExecutor != null) {
            serverExecutor.shutdownNow();
        }
    }

    @Test
    void shouldForwardTwentyConcurrentRequestsThroughRealHttpClient()
            throws Exception {

        Sandbox sandbox = new Sandbox();

        sandbox.setName("Concurrency Test");

        sandbox.setTargetBaseUrl(
                "http://localhost:" + mockServer.getAddress().getPort()
        );

        sandbox.setEnabled(true);
        sandbox.setLatencyMs(0);
        sandbox.setFailureRate(0.0);
        sandbox.setTimeoutMs(0);

        List<CompletableFuture<ResponseEntity<String>>> futures =
                new ArrayList<>();

        CountDownLatch startLatch = new CountDownLatch(1);

        // Submit 20 concurrent HTTP forwarding operations.
        for (int i = 1; i <= CONCURRENT_REQUESTS; i++) {

            final int requestNumber = i;

            CompletableFuture<ResponseEntity<String>> future =
                    CompletableFuture.supplyAsync(() -> {

                        try {

                            startLatch.await();

                            return forwardingService.forwardRequest(
                                    sandbox,
                                    HttpMethod.GET,
                                    "/posts/" + requestNumber,
                                    Map.of(),
                                    null
                            ).block(Duration.ofSeconds(20));

                        } catch (InterruptedException exception) {

                            Thread.currentThread().interrupt();

                            throw new RuntimeException(exception);
                        }

                    }, clientExecutor);

            futures.add(future);
        }

        try {

            // Release all client requests together.
            startLatch.countDown();

            // Verify that all requests reached the HTTP server
            // before allowing any of them to finish.
            boolean allRequestsArrived =
                    requestsEntered.await(10, TimeUnit.SECONDS);

            assertTrue(
                    allRequestsArrived,
                    "All 20 requests should reach the mock HTTP server concurrently"
            );

        } finally {

            releaseRequests.countDown();
        }

        List<ResponseEntity<String>> responses =
                new ArrayList<>();

        for (CompletableFuture<ResponseEntity<String>> future : futures) {

            responses.add(
                    future.get(25, TimeUnit.SECONDS)
            );
        }

        // Verify response count.
        assertEquals(
                CONCURRENT_REQUESTS,
                responses.size()
        );

        // Verify every response.
        for (int i = 0; i < CONCURRENT_REQUESTS; i++) {

            ResponseEntity<String> response = responses.get(i);

            assertEquals(
                    200,
                    response.getStatusCode().value()
            );

            assertEquals(
                    "served:/posts/" + (i + 1),
                    response.getBody()
            );
        }

        // Verify every unique path reached the mock server.
        assertEquals(
                CONCURRENT_REQUESTS,
                receivedPaths.size()
        );

        for (int i = 1; i <= CONCURRENT_REQUESTS; i++) {

            assertTrue(
                    receivedPaths.contains("/posts/" + i),
                    "Missing request path: /posts/" + i
            );
        }

        // Verify DNS resolution happened for every request.
        verify(
                dnsResolver,
                times(CONCURRENT_REQUESTS)
        ).resolve("localhost");

        System.out.println(
                "CONCURRENT HTTP FORWARDING TEST PASSED | Requests: "
                        + responses.size()
        );
    }
}
