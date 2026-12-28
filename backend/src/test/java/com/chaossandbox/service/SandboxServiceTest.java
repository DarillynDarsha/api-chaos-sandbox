package com.chaossandbox.service;

import com.chaossandbox.entity.Sandbox;
import com.chaossandbox.entity.User;
import com.chaossandbox.forwarding.TargetUrlValidator;
import com.chaossandbox.repository.SandboxRepository;
import com.chaossandbox.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SandboxServiceTest {

    @Mock
    private SandboxRepository sandboxRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TargetUrlValidator targetUrlValidator;

    @InjectMocks
    private SandboxService sandboxService;

    private User testUser;

    private static final String TEST_EMAIL = "test@example.com";
    private static final Long TEST_USER_ID = 1L;

    @BeforeEach
    void setUp() {

        testUser = new User();

        ReflectionTestUtils.setField(
                testUser,
                "id",
                TEST_USER_ID
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        TEST_EMAIL,
                        null,
                        List.of()
                )
        );

        when(userRepository.findByEmailIgnoreCase(TEST_EMAIL))
                .thenReturn(Optional.of(testUser));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // =========================================
    // GET ALL SANDBOXES
    // =========================================

    @Test
    void shouldReturnAllSandboxes() {

        List<Sandbox> sandboxes = List.of(
                createValidSandbox(),
                createValidSandbox()
        );

        when(sandboxRepository.findByOwner_Id(TEST_USER_ID))
                .thenReturn(sandboxes);

        List<Sandbox> result = sandboxService.getAllSandboxes();

        assertEquals(2, result.size());

        verify(sandboxRepository).findByOwner_Id(TEST_USER_ID);
    }

    // =========================================
    // GET SANDBOX BY ID
    // =========================================

    @Test
    void shouldReturnSandboxWhenIdExists() {

        Sandbox sandbox = createValidSandbox();

        when(sandboxRepository.findByIdAndOwner_Id(1L, TEST_USER_ID))
                .thenReturn(Optional.of(sandbox));

        Sandbox result = sandboxService.getSandboxById(1L);

        assertNotNull(result);
        assertSame(sandbox, result);

        verify(sandboxRepository)
                .findByIdAndOwner_Id(1L, TEST_USER_ID);
    }

    @Test
    void shouldThrowExceptionWhenSandboxNotFound() {

        when(sandboxRepository.findByIdAndOwner_Id(99L, TEST_USER_ID))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> sandboxService.getSandboxById(99L)
        );

        assertEquals(404, exception.getStatusCode().value());
        assertEquals("Sandbox not found", exception.getReason());
    }

    // =========================================
    // CREATE SANDBOX
    // =========================================

    @Test
    void shouldCreateSandboxSuccessfully() {

        Sandbox sandbox = createValidSandbox();

        when(sandboxRepository.save(sandbox))
                .thenReturn(sandbox);

        Sandbox result = sandboxService.createSandbox(sandbox);

        assertNotNull(result);
        assertSame(sandbox, result);
        assertSame(testUser, result.getOwner());

        verify(targetUrlValidator)
                .validate("https://jsonplaceholder.typicode.com");

        verify(sandboxRepository).save(sandbox);
    }

    @Test
    void shouldRejectSandboxWithEmptyName() {

        Sandbox sandbox = createValidSandbox();
        sandbox.setName(" ");

        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxService.createSandbox(sandbox)
        );

        verifyNoInteractions(targetUrlValidator);
        verify(sandboxRepository, never()).save(any());
    }

    @Test
    void shouldRejectSandboxWithNullName() {

        Sandbox sandbox = createValidSandbox();
        sandbox.setName(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxService.createSandbox(sandbox)
        );

        verify(sandboxRepository, never()).save(any());
    }

    @Test
    void shouldRejectSandboxWithEmptyTargetUrl() {

        Sandbox sandbox = createValidSandbox();
        sandbox.setTargetBaseUrl("");

        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxService.createSandbox(sandbox)
        );

        verify(sandboxRepository, never()).save(any());
    }

    @Test
    void shouldRejectSandboxWithNullTargetUrl() {

        Sandbox sandbox = createValidSandbox();
        sandbox.setTargetBaseUrl(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxService.createSandbox(sandbox)
        );

        verify(sandboxRepository, never()).save(any());
    }

    // =========================================
    // LATENCY VALIDATION
    // =========================================

    @Test
    void shouldRejectNegativeLatency() {

        Sandbox sandbox = createValidSandbox();
        sandbox.setLatencyMs(-1);

        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxService.createSandbox(sandbox)
        );

        verify(sandboxRepository, never()).save(any());
    }

    @Test
    void shouldRejectLatencyAboveMaximum() {

        Sandbox sandbox = createValidSandbox();
        sandbox.setLatencyMs(60001);

        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxService.createSandbox(sandbox)
        );

        verify(sandboxRepository, never()).save(any());
    }

    @Test
    void shouldRejectNullLatency() {

        Sandbox sandbox = createValidSandbox();
        sandbox.setLatencyMs(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxService.createSandbox(sandbox)
        );

        verify(sandboxRepository, never()).save(any());
    }

    // =========================================
    // FAILURE RATE VALIDATION
    // =========================================

    @Test
    void shouldRejectNegativeFailureRate() {

        Sandbox sandbox = createValidSandbox();
        sandbox.setFailureRate(-1.0);

        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxService.createSandbox(sandbox)
        );

        verify(sandboxRepository, never()).save(any());
    }

    @Test
    void shouldRejectFailureRateAboveMaximum() {

        Sandbox sandbox = createValidSandbox();
        sandbox.setFailureRate(101.0);

        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxService.createSandbox(sandbox)
        );

        verify(sandboxRepository, never()).save(any());
    }

    @Test
    void shouldRejectNullFailureRate() {

        Sandbox sandbox = createValidSandbox();
        sandbox.setFailureRate(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxService.createSandbox(sandbox)
        );

        verify(sandboxRepository, never()).save(any());
    }

    // =========================================
    // TIMEOUT VALIDATION
    // =========================================

    @Test
    void shouldRejectNegativeTimeout() {

        Sandbox sandbox = createValidSandbox();
        sandbox.setTimeoutMs(-1);

        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxService.createSandbox(sandbox)
        );

        verify(sandboxRepository, never()).save(any());
    }

    @Test
    void shouldRejectTimeoutAboveMaximum() {

        Sandbox sandbox = createValidSandbox();
        sandbox.setTimeoutMs(60001);

        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxService.createSandbox(sandbox)
        );

        verify(sandboxRepository, never()).save(any());
    }

    @Test
    void shouldRejectNullTimeout() {

        Sandbox sandbox = createValidSandbox();
        sandbox.setTimeoutMs(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxService.createSandbox(sandbox)
        );

        verify(sandboxRepository, never()).save(any());
    }

    // =========================================
    // UPDATE SANDBOX
    // =========================================

    @Test
    void shouldUpdateSandboxSuccessfully() {

        Sandbox existingSandbox = createValidSandbox();
        Sandbox updatedSandbox = createValidSandbox();

        updatedSandbox.setName("Updated Sandbox");
        updatedSandbox.setTargetBaseUrl("https://api.example.com");
        updatedSandbox.setEnabled(false);
        updatedSandbox.setLatencyMs(2000);
        updatedSandbox.setFailureRate(25.0);
        updatedSandbox.setTimeoutMs(10000);

        when(sandboxRepository.findByIdAndOwner_Id(1L, TEST_USER_ID))
                .thenReturn(Optional.of(existingSandbox));

        when(sandboxRepository.save(existingSandbox))
                .thenReturn(existingSandbox);

        Sandbox result =
                sandboxService.updateSandbox(1L, updatedSandbox);

        assertNotNull(result);

        assertEquals("Updated Sandbox", result.getName());
        assertEquals("https://api.example.com", result.getTargetBaseUrl());
        assertFalse(result.isEnabled());
        assertEquals(2000, result.getLatencyMs());
        assertEquals(25.0, result.getFailureRate());
        assertEquals(10000, result.getTimeoutMs());

        verify(sandboxRepository).save(existingSandbox);
    }

    @Test
    void shouldThrowExceptionWhenUpdatingNonExistingSandbox() {

        when(sandboxRepository.findByIdAndOwner_Id(99L, TEST_USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> sandboxService.updateSandbox(
                        99L,
                        createValidSandbox()
                )
        );

        verify(sandboxRepository, never()).save(any());
    }

    // =========================================
    // DELETE SANDBOX
    // =========================================

    @Test
    void shouldDeleteSandboxSuccessfully() {

        Sandbox sandbox = createValidSandbox();

        when(sandboxRepository.findByIdAndOwner_Id(1L, TEST_USER_ID))
                .thenReturn(Optional.of(sandbox));

        sandboxService.deleteSandbox(1L);

        verify(sandboxRepository).delete(sandbox);
    }

    @Test
    void shouldNotDeleteWhenSandboxDoesNotExist() {

        when(sandboxRepository.findByIdAndOwner_Id(99L, TEST_USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> sandboxService.deleteSandbox(99L)
        );

        verify(sandboxRepository, never()).delete(any());
    }

    // =========================================
    // TEST DATA
    // =========================================

    private Sandbox createValidSandbox() {

        Sandbox sandbox = new Sandbox();

        sandbox.setName("Test Sandbox");

        sandbox.setTargetBaseUrl(
                "https://jsonplaceholder.typicode.com"
        );

        sandbox.setEnabled(true);
        sandbox.setLatencyMs(1000);
        sandbox.setFailureRate(10.0);
        sandbox.setTimeoutMs(5000);

        return sandbox;
    }
}
