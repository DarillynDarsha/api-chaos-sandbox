package com.chaossandbox.controller;

import com.chaossandbox.entity.Sandbox;
import com.chaossandbox.entity.User;
import com.chaossandbox.repository.SandboxRepository;
import com.chaossandbox.repository.UserRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SandboxControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SandboxRepository sandboxRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private User testUser;
    private String jwtToken;

    @BeforeEach
    void setUp() throws Exception {

        String registerRequest = objectMapper.writeValueAsString(
                Map.of(
                        "fullName", "Sandbox Integration Tester",
                        "email", "sandbox.integration@test.com",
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

        testUser = userRepository.findByEmailIgnoreCase(
                "sandbox.integration@test.com"
        ).orElseThrow();

    }

    private Sandbox createTestSandbox() {

        Sandbox sandbox = new Sandbox();

        sandbox.setName("Integration Test Sandbox");
        sandbox.setTargetBaseUrl("https://jsonplaceholder.typicode.com");
        sandbox.setEnabled(true);
        sandbox.setLatencyMs(100);
        sandbox.setFailureRate(5.0);
        sandbox.setTimeoutMs(5000);
        sandbox.setOwner(testUser);

        return sandboxRepository.save(sandbox);
    }

    private String authorizationHeader() {
        return "Bearer " + jwtToken;
    }

    // GET ALL SANDBOXES
    @Test
    void shouldGetAllSandboxes() throws Exception {

        createTestSandbox();

        mockMvc.perform(get("/api/sandboxes")
                        .header("Authorization", authorizationHeader()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray());
    }

    // GET SANDBOX BY ID
    @Test
    void shouldGetSandboxById() throws Exception {

        Sandbox sandbox = createTestSandbox();

        mockMvc.perform(get("/api/sandboxes/{id}", sandbox.getId())
                        .header("Authorization", authorizationHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sandbox.getId()))
                .andExpect(jsonPath("$.name")
                        .value("Integration Test Sandbox"))
                .andExpect(jsonPath("$.targetBaseUrl")
                        .value("https://jsonplaceholder.typicode.com"))
                .andExpect(jsonPath("$.enabled").value(true));
    }

    // CREATE SANDBOX
    @Test
    void shouldCreateSandbox() throws Exception {

        Sandbox sandbox = new Sandbox();

        sandbox.setName("Created Through Integration Test");
        sandbox.setTargetBaseUrl("https://jsonplaceholder.typicode.com");
        sandbox.setEnabled(true);
        sandbox.setLatencyMs(200);
        sandbox.setFailureRate(10.0);
        sandbox.setTimeoutMs(3000);

        mockMvc.perform(post("/api/sandboxes")
                        .header("Authorization", authorizationHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sandbox)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name")
                        .value("Created Through Integration Test"))
                .andExpect(jsonPath("$.latencyMs").value(200))
                .andExpect(jsonPath("$.failureRate").value(10.0));
    }

    // UPDATE SANDBOX
    @Test
    void shouldUpdateSandbox() throws Exception {

        Sandbox existing = createTestSandbox();

        Sandbox updated = new Sandbox();

        updated.setName("Updated Integration Sandbox");
        updated.setTargetBaseUrl("https://jsonplaceholder.typicode.com");
        updated.setEnabled(false);
        updated.setLatencyMs(500);
        updated.setFailureRate(25.0);
        updated.setTimeoutMs(8000);

        mockMvc.perform(put("/api/sandboxes/{id}", existing.getId())
                        .header("Authorization", authorizationHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updated)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(existing.getId()))
                .andExpect(jsonPath("$.name")
                        .value("Updated Integration Sandbox"))
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.latencyMs").value(500))
                .andExpect(jsonPath("$.failureRate").value(25.0));
    }

    // DELETE SANDBOX
    @Test
    void shouldDeleteSandbox() throws Exception {

        Sandbox sandbox = createTestSandbox();

        mockMvc.perform(delete("/api/sandboxes/{id}", sandbox.getId())
                        .header("Authorization", authorizationHeader()))
                .andExpect(status().isNoContent());

        assertFalse(sandboxRepository.existsById(sandbox.getId()));
    }
}
