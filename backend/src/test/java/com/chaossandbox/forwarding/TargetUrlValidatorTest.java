package com.chaossandbox.forwarding;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TargetUrlValidatorTest {

    private TargetUrlValidator validator;

    @BeforeEach
    void setUp() {
        validator = new TargetUrlValidator();
    }

    // ==============================
    // VALID URL TESTS
    // ==============================

    @Test
    void shouldAcceptValidHttpUrl() {

        assertDoesNotThrow(() ->
                validator.validate("http://8.8.8.8")
        );
    }

    @Test
    void shouldAcceptValidHttpsUrl() {

        assertDoesNotThrow(() ->
                validator.validate("https://8.8.8.8")
        );
    }

    // ==============================
    // EMPTY URL TESTS
    // ==============================

    @Test
    void shouldRejectNullUrl() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate(null)
        );
    }

    @Test
    void shouldRejectEmptyUrl() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("")
        );
    }

    @Test
    void shouldRejectBlankUrl() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("   ")
        );
    }

    // ==============================
    // SCHEME VALIDATION
    // ==============================

    @Test
    void shouldRejectFtpUrl() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("ftp://8.8.8.8")
        );
    }

    @Test
    void shouldRejectFileUrl() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("file:///etc/passwd")
        );
    }

    @Test
    void shouldRejectUrlWithoutScheme() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("8.8.8.8")
        );
    }

    // ==============================
    // HOST VALIDATION
    // ==============================

    @Test
    void shouldRejectInvalidHostname() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("https:///posts")
        );
    }

    @Test
    void shouldRejectLocalhost() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("http://localhost:8080")
        );
    }

    @Test
    void shouldRejectLocalhostSubdomain() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("http://api.localhost")
        );
    }

    @Test
    void shouldRejectMetadataHostname() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate(
                        "http://metadata.google.internal"
                )
        );
    }

    // ==============================
    // CREDENTIAL VALIDATION
    // ==============================

    @Test
    void shouldRejectEmbeddedCredentials() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate(
                        "https://user:password@8.8.8.8"
                )
        );
    }

    // ==============================
    // FRAGMENT VALIDATION
    // ==============================

    @Test
    void shouldRejectUrlFragments() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate(
                        "https://8.8.8.8/posts#section"
                )
        );
    }

    // ==============================
    // IPV4 SSRF PROTECTION
    // ==============================

    @Test
    void shouldRejectLoopbackIp() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("http://127.0.0.1")
        );
    }

    @Test
    void shouldRejectPrivateIp() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("http://192.168.1.1")
        );
    }

    @Test
    void shouldRejectPrivateClassAIp() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("http://10.0.0.1")
        );
    }

    @Test
    void shouldRejectPrivateClassBIp() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("http://172.16.0.1")
        );
    }

    @Test
    void shouldRejectCloudMetadataIp() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("http://169.254.169.254")
        );
    }

    @Test
    void shouldRejectCarrierGradeNatIp() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("http://100.64.0.1")
        );
    }

    // ==============================
    // IPV6 SSRF PROTECTION
    // ==============================

    @Test
    void shouldRejectIpv6Loopback() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("http://[::1]")
        );
    }

    @Test
    void shouldRejectIpv6UniqueLocalAddress() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("http://[fc00::1]")
        );
    }

    @Test
    void shouldRejectIpv6LinkLocalAddress() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("http://[fe80::1]")
        );
    }
}