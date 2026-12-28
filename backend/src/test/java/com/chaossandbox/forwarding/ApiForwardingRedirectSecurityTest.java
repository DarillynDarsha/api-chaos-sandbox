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

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApiForwardingRedirectSecurityTest {

    @Mock
    private ValidatedDnsResolver dnsResolver;

    @Mock
    private TargetUrlValidator targetUrlValidator;

    @Mock
    private ChaosEngineService chaosEngineService;

    private ApiForwardingService forwardingService;

    private HttpServer sourceServer;

    private HttpServer destinationServer;

    private final AtomicInteger destinationRequests =
            new AtomicInteger(0);

    @BeforeEach
    void setUp() throws Exception {

        WebClientConfig webClientConfig =
                new WebClientConfig();

        forwardingService = new ApiForwardingService(
                webClientConfig,
                dnsResolver,
                targetUrlValidator,
                chaosEngineService
        );

        InetAddress loopback =
                InetAddress.getByName("127.0.0.1");

        // Private destination server.
        destinationServer = HttpServer.create(
                new InetSocketAddress(loopback, 0),
                0
        );

        destinationServer.createContext("/private", exchange -> {

            destinationRequests.incrementAndGet();

            byte[] response = "PRIVATE DESTINATION REACHED"
                    .getBytes();

            exchange.sendResponseHeaders(200, response.length);

            exchange.getResponseBody().write(response);

            exchange.close();
        });

        destinationServer.start();

        // Original API server.
        sourceServer = HttpServer.create(
                new InetSocketAddress(loopback, 0),
                0
        );

        sourceServer.createContext("/redirect", exchange -> {

            String redirectUrl =
                    "http://localhost:"
                            + destinationServer.getAddress().getPort()
                            + "/private";

            exchange.getResponseHeaders().set(
                    "Location",
                    redirectUrl
            );

            exchange.sendResponseHeaders(302, -1);

            exchange.close();
        });

        sourceServer.start();

        // Test-only DNS pinning.
        when(dnsResolver.resolve("localhost"))
                .thenReturn(List.of(loopback));

        // Disable chaos effects.
        when(chaosEngineService.applyChaos(any(Sandbox.class)))
                .thenReturn(Mono.empty());
    }

    @AfterEach
    void tearDown() {

        if (sourceServer != null) {
            sourceServer.stop(0);
        }

        if (destinationServer != null) {
            destinationServer.stop(0);
        }
    }

    @Test
    void shouldNotFollowRedirectToPrivateDestination()
            throws Exception {

        Sandbox sandbox = new Sandbox();

        sandbox.setName("Redirect Security Test");

        sandbox.setTargetBaseUrl(
                "http://localhost:"
                        + sourceServer.getAddress().getPort()
        );

        sandbox.setEnabled(true);
        sandbox.setLatencyMs(0);
        sandbox.setFailureRate(0.0);
        sandbox.setTimeoutMs(0);

        ResponseEntity<String> response =
                forwardingService.forwardRequest(
                        sandbox,
                        HttpMethod.GET,
                        "/redirect",
                        Map.of(),
                        null
                ).block(Duration.ofSeconds(10));

        assertNotNull(response);

        // Original redirect response must be preserved.
        assertEquals(
                302,
                response.getStatusCode().value()
        );

        // Verify redirect destination is returned in Location.
        assertNotNull(
                response.getHeaders().getLocation()
        );

        assertTrue(
                response.getHeaders()
                        .getLocation()
                        .toString()
                        .contains("/private")
        );

        // Private destination must never receive the request.
        assertEquals(
                0,
                destinationRequests.get(),
                "HTTP client must not follow redirects to private destinations"
        );

        verify(
                dnsResolver,
                times(1)
        ).resolve("localhost");

        System.out.println(
                "REDIRECT SECURITY TEST PASSED"
                        + " | Status: "
                        + response.getStatusCode()
                        + " | Private destination requests: "
                        + destinationRequests.get()
        );
    }
}
