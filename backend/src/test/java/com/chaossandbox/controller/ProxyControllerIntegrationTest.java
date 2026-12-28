package com.chaossandbox.controller;

import com.chaossandbox.entity.Sandbox;
import com.chaossandbox.entity.User;
import com.chaossandbox.repository.SandboxRepository;
import com.chaossandbox.repository.UserRepository;
import com.chaossandbox.repository.TrafficLogRepository;
import com.chaossandbox.repository.RegressionTestRunRepository;
import com.chaossandbox.forwarding.ApiForwardingService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import reactor.core.publisher.Mono;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;

@SpringBootTest
@AutoConfigureMockMvc
class ProxyControllerIntegrationTest {

    private static final int CONCURRENT_REQUESTS = 20;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SandboxRepository sandboxRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TrafficLogRepository trafficLogRepository;

    @Autowired
    private RegressionTestRunRepository regressionTestRunRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ApiForwardingService forwardingService;

    private final List<Long> createdSandboxIds = new ArrayList<>();

    private User testUser;
    private String jwtToken;

    // AUTHENTICATED TEST USER
    @BeforeEach
    void setUp() throws Exception {

        String email = "proxy.integration."
                + UUID.randomUUID()
                + "@test.com";

        String registerRequest = objectMapper.writeValueAsString(
                Map.of(
                        "fullName", "Proxy Integration Tester",
                        "email", email,
                        "password", "Integration@123"
                )
        );

        String response = mockMvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registerRequest)
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode responseJson = objectMapper.readTree(response);

        jwtToken = responseJson.get("token").stringValue();

        testUser = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow();
    }

    private String authorizationHeader() {
        return "Bearer " + jwtToken;
    }

    // CREATE TEST SANDBOX
    private Sandbox createSandbox(boolean enabled) {

        Sandbox sandbox = new Sandbox();

        sandbox.setName("Proxy Integration Test");
        sandbox.setTargetBaseUrl(
                "https://jsonplaceholder.typicode.com");
        sandbox.setEnabled(enabled);
        sandbox.setLatencyMs(0);
        sandbox.setFailureRate(0.0);
        sandbox.setTimeoutMs(5000);
        sandbox.setOwner(testUser);

        Sandbox saved = sandboxRepository.saveAndFlush(sandbox);

        createdSandboxIds.add(saved.getId());

        return saved;
    }

    // REQUEST JSON
    private String requestJson(String method, String path) {

        return """
                {
                    "method": "%s",
                    "path": "%s"
                }
                """.formatted(method, path);
    }

    // HANDLE ASYNC MOCK MVC REQUEST
    private MvcResult performAsync(
            Long sandboxId,
            String method) throws Exception {

        return performAsync(sandboxId, method, "/posts/1");
    }

    private MvcResult performAsync(
            Long sandboxId,
            String method,
            String path) throws Exception {

        MvcResult result = mockMvc.perform(
                post("/api/sandboxes/{id}/proxy", sandboxId)
                        .header("Authorization", authorizationHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(method, path))
        ).andReturn();

        if (result.getRequest().isAsyncStarted()) {

            return mockMvc.perform(
                    asyncDispatch(result)
            ).andReturn();
        }

        return result;
    }

    // CLEANUP TEST DATA
    @AfterEach
    void cleanup() {

        for (Long sandboxId : createdSandboxIds) {

            regressionTestRunRepository.deleteAll(
                    regressionTestRunRepository
                            .findBySandbox_IdOrderByExecutedAtDesc(
                                    sandboxId)
            );

            trafficLogRepository.deleteAll(
                    trafficLogRepository
                            .findBySandboxIdOrderByCreatedAtDesc(
                                    sandboxId)
            );

            sandboxRepository.deleteById(sandboxId);
        }

        createdSandboxIds.clear();
    }

    // SUCCESSFUL PROXY REQUEST
    @Test
    void shouldForwardRequestSuccessfully() throws Exception {

        Sandbox sandbox = createSandbox(true);

        when(forwardingService.forwardRequest(
                any(Sandbox.class),
                eq(HttpMethod.GET),
                eq("/posts/1"),
                any(),
                isNull()
        )).thenReturn(
                Mono.just(ResponseEntity.ok(
                        "{\"id\":1,\"title\":\"Test Post\"}"))
        );

        MvcResult result = performAsync(sandbox.getId(), "GET");

        assertEquals(200, result.getResponse().getStatus());

        verify(forwardingService).forwardRequest(
                any(Sandbox.class),
                eq(HttpMethod.GET),
                eq("/posts/1"),
                any(),
                isNull()
        );

        var logs = trafficLogRepository
                .findBySandboxIdOrderByCreatedAtDesc(
                        sandbox.getId());

        assertEquals(1, logs.size());
        assertEquals(200, logs.get(0).getResponseStatus());
        assertTrue(logs.get(0).getSuccessful());
        assertEquals("/posts/1", logs.get(0).getRequestPath());
    }

    // DISABLED SANDBOX
    @Test
    void shouldRejectDisabledSandbox() throws Exception {

        Sandbox sandbox = createSandbox(false);

        MvcResult result = performAsync(
                sandbox.getId(), "GET");

        assertEquals(503, result.getResponse().getStatus());

        assertEquals(
                "Sandbox is currently disabled",
                result.getResponse().getContentAsString()
        );

        verifyNoInteractions(forwardingService);
    }

    // INVALID HTTP METHOD
    @Test
    void shouldRejectUnsupportedHttpMethod() throws Exception {

        Sandbox sandbox = createSandbox(true);

        MvcResult result = performAsync(
                sandbox.getId(), "TRACE");

        assertEquals(400, result.getResponse().getStatus());

        verifyNoInteractions(forwardingService);
    }

    // FAILED FORWARDING
    @Test
    void shouldSaveFailedForwardingRequest() throws Exception {

        Sandbox sandbox = createSandbox(true);

        when(forwardingService.forwardRequest(
                any(Sandbox.class),
                eq(HttpMethod.GET),
                eq("/posts/1"),
                any(),
                isNull()
        )).thenReturn(
                Mono.error(
                        new RuntimeException("Forwarding failed"))
        );

        MvcResult result = performAsync(
                sandbox.getId(), "GET");

        assertEquals(500, result.getResponse().getStatus());

        var logs = trafficLogRepository
                .findBySandboxIdOrderByCreatedAtDesc(
                        sandbox.getId());

        assertEquals(1, logs.size());
        assertEquals(500, logs.get(0).getResponseStatus());
        assertFalse(logs.get(0).getSuccessful());

        assertEquals(
                "Forwarding failed",
                logs.get(0).getErrorMessage()
        );
    }

    // CONCURRENT PROXY REQUESTS
    @Test
    void shouldHandleTwentyConcurrentProxyRequests() throws Exception {

        Sandbox sandbox = createSandbox(true);

        when(forwardingService.forwardRequest(
                any(Sandbox.class),
                eq(HttpMethod.GET),
                anyString(),
                any(),
                isNull()
        )).thenAnswer(invocation -> {

            String path = invocation.getArgument(2);

            return Mono.just(
                    ResponseEntity.ok("response-for-" + path)
            );
        });

        ExecutorService executor =
                Executors.newFixedThreadPool(CONCURRENT_REQUESTS);

        CountDownLatch readyLatch =
                new CountDownLatch(CONCURRENT_REQUESTS);

        CountDownLatch startLatch =
                new CountDownLatch(1);

        List<Future<MvcResult>> futures = new ArrayList<>();

        try {

            for (int i = 1; i <= CONCURRENT_REQUESTS; i++) {

                final String path = "/posts/" + i;

                Future<MvcResult> future = executor.submit(() -> {

                    readyLatch.countDown();

                    if (!startLatch.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException(
                                "Concurrent test start timed out");
                    }

                    return performAsync(
                            sandbox.getId(),
                            "GET",
                            path
                    );
                });

                futures.add(future);
            }

            assertTrue(
                    readyLatch.await(10, TimeUnit.SECONDS),
                    "All request threads should become ready"
            );

            startLatch.countDown();

            Set<String> actualResponses = new HashSet<>();

            for (Future<MvcResult> future : futures) {

                MvcResult result = future.get(
                        30, TimeUnit.SECONDS);

                assertEquals(
                        200,
                        result.getResponse().getStatus(),
                        "Every concurrent request should succeed"
                );

                actualResponses.add(
                        result.getResponse().getContentAsString()
                );
            }

            assertEquals(
                    CONCURRENT_REQUESTS,
                    actualResponses.size(),
                    "Responses must not be mixed"
            );

            for (int i = 1; i <= CONCURRENT_REQUESTS; i++) {

                assertTrue(
                        actualResponses.contains(
                                "response-for-/posts/" + i),
                        "Missing response for request " + i
                );
            }

            verify(forwardingService, times(CONCURRENT_REQUESTS))
                    .forwardRequest(
                            any(Sandbox.class),
                            eq(HttpMethod.GET),
                            anyString(),
                            any(),
                            isNull()
                    );

            var logs = trafficLogRepository
                    .findBySandboxIdOrderByCreatedAtDesc(
                            sandbox.getId());

            assertEquals(
                    CONCURRENT_REQUESTS,
                    logs.size(),
                    "All concurrent requests should have traffic logs"
            );

            Set<String> loggedPaths = new HashSet<>();

            for (var log : logs) {

                assertEquals(200, log.getResponseStatus());
                assertTrue(log.getSuccessful());

                loggedPaths.add(log.getRequestPath());
            }

            assertEquals(
                    CONCURRENT_REQUESTS,
                    loggedPaths.size()
            );

            for (int i = 1; i <= CONCURRENT_REQUESTS; i++) {

                assertTrue(
                        loggedPaths.contains("/posts/" + i),
                        "Missing traffic log for /posts/" + i
                );
            }

        } finally {

            startLatch.countDown();

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(10, TimeUnit.SECONDS),
                    "Concurrent request executor should terminate"
            );
        }
    }
}