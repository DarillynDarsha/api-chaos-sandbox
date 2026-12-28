package com.chaossandbox.forwarding;

import org.junit.jupiter.api.Test;

import java.net.Inet6Address;
import java.net.InetAddress;

import static org.junit.jupiter.api.Assertions.*;

class IpAddressSafetyTest {

    @Test
    void shouldAllowPublicIpv4() throws Exception {
        assertFalse(IpAddressSafety.isUnsafe(
                InetAddress.getByName("8.8.8.8")));
    }

    @Test
    void shouldRejectPrivateIpv4() throws Exception {
        assertTrue(IpAddressSafety.isUnsafe(
                InetAddress.getByName("192.168.1.1")));
    }

    @Test
    void shouldRejectDocumentationIpv4() throws Exception {
        assertTrue(IpAddressSafety.isUnsafe(
                InetAddress.getByName("203.0.113.10")));
    }

    @Test
    void shouldRejectBenchmarkIpv4() throws Exception {
        assertTrue(IpAddressSafety.isUnsafe(
                InetAddress.getByName("198.18.0.1")));
    }

    @Test
    void shouldReject192_0_0_1() throws Exception {
        assertTrue(IpAddressSafety.isUnsafe(
                InetAddress.getByName("192.0.0.1")));
    }

    @Test
    void shouldAllowGloballyReachable192_0_0_9() throws Exception {
        assertFalse(IpAddressSafety.isUnsafe(
                InetAddress.getByName("192.0.0.9")));
    }

    @Test
    void shouldAllowGloballyReachable192_0_0_10() throws Exception {
        assertFalse(IpAddressSafety.isUnsafe(
                InetAddress.getByName("192.0.0.10")));
    }

    @Test
    void shouldRejectIpv4MappedLoopback() throws Exception {
        byte[] bytes = new byte[16];
        bytes[10] = (byte) 0xFF;
        bytes[11] = (byte) 0xFF;
        bytes[12] = 127;
        bytes[15] = 1;

        InetAddress address =
                Inet6Address.getByAddress(null, bytes, -1);

        assertTrue(IpAddressSafety.isUnsafe(address));
    }

    @Test
    void shouldRejectIpv4MappedPrivateAddress() throws Exception {
        byte[] bytes = new byte[16];
        bytes[10] = (byte) 0xFF;
        bytes[11] = (byte) 0xFF;
        bytes[12] = (byte) 192;
        bytes[13] = (byte) 168;
        bytes[14] = 1;
        bytes[15] = 1;

        InetAddress address =
                Inet6Address.getByAddress(null, bytes, -1);

        assertTrue(IpAddressSafety.isUnsafe(address));
    }

    @Test
    void shouldRejectIpv6Loopback() throws Exception {
        assertTrue(IpAddressSafety.isUnsafe(
                InetAddress.getByName("::1")));
    }

    @Test
    void shouldRejectIpv6UniqueLocal() throws Exception {
        assertTrue(IpAddressSafety.isUnsafe(
                InetAddress.getByName("fc00::1")));
    }

    @Test
    void shouldRejectIpv6DocumentationRange() throws Exception {
        assertTrue(IpAddressSafety.isUnsafe(
                InetAddress.getByName("2001:db8::1")));
    }

    @Test
    void shouldRejectIpv6SixToFourRange() throws Exception {
        assertTrue(IpAddressSafety.isUnsafe(
                InetAddress.getByName("2002::1")));
    }

    @Test
    void shouldRejectIpv6Documentation3fffRange() throws Exception {
        assertTrue(IpAddressSafety.isUnsafe(
                InetAddress.getByName("3fff::1")));
    }

    @Test
    void shouldNotOverblockIpv6AddressOutside3fffDocumentationRange()
            throws Exception {

        assertFalse(IpAddressSafety.isUnsafe(
                InetAddress.getByName("3ff0::1")));
    }

    @Test
    void shouldRejectIpv6Multicast() throws Exception {
        assertTrue(IpAddressSafety.isUnsafe(
                InetAddress.getByName("ff02::1")));
    }
}
