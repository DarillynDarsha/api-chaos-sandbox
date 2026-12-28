package com.chaossandbox.forwarding;

import java.net.InetAddress;

public final class IpAddressSafety {

    private IpAddressSafety() {
    }

    public static boolean isUnsafe(InetAddress address) {

        if (address == null) {
            return true;
        }

        byte[] bytes = address.getAddress();

        if (bytes.length == 4) {
            return isUnsafeIpv4(bytes);
        }

        if (bytes.length == 16) {
            return isUnsafeIpv6(bytes);
        }

        return true;
    }

    private static boolean isUnsafeIpv4(byte[] bytes) {

        int first = bytes[0] & 0xFF;
        int second = bytes[1] & 0xFF;
        int third = bytes[2] & 0xFF;
        int fourth = bytes[3] & 0xFF;

        return first == 0
                || first == 10
                || first == 127
                || (first == 100 && second >= 64 && second <= 127)
                || (first == 169 && second == 254)
                || (first == 172 && second >= 16 && second <= 31)

                // IPv4 special-purpose and documentation ranges
                || (first == 192 && second == 0 && third == 0
                    && fourth != 9 && fourth != 10)
                || (first == 192 && second == 0 && third == 2)
                || (first == 192 && second == 168)
                || (first == 192 && second == 88 && third == 99)
                || (first == 198 && (second == 18 || second == 19))
                || (first == 198 && second == 51 && third == 100)
                || (first == 203 && second == 0 && third == 113)

                // Multicast and reserved ranges
                || first >= 224

                // Java built-in address restrictions
                || isJavaRestrictedAddress(bytes);
    }

    private static boolean isUnsafeIpv6(byte[] bytes) {

        // Handle IPv4-mapped IPv6 addresses (::ffff:x.x.x.x)
        boolean ipv4Mapped = true;

        for (int i = 0; i < 10; i++) {
            if (bytes[i] != 0) {
                ipv4Mapped = false;
                break;
            }
        }

        if (ipv4Mapped
                && bytes[10] == (byte) 0xFF
                && bytes[11] == (byte) 0xFF) {

            byte[] ipv4 = {
                    bytes[12],
                    bytes[13],
                    bytes[14],
                    bytes[15]
            };

            return isUnsafeIpv4(ipv4);
        }

        int first = bytes[0] & 0xFF;
        int second = bytes[1] & 0xFF;
        int third = bytes[2] & 0xFF;
        int fourth = bytes[3] & 0xFF;

        // Allow only global unicast IPv6 addresses (2000::/3)
        if ((first & 0xE0) != 0x20) {
            return true;
        }

        // Teredo tunneling and other special-purpose ranges (2001::/23)
        if (first == 0x20
                && second == 0x01
                && (third & 0xFE) == 0x00) {
            return true;
        }

        // Documentation range: 2001:db8::/32
        if (first == 0x20
                && second == 0x01
                && third == 0x0D
                && fourth == 0xB8) {
            return true;
        }

        // 6to4 transition addresses: 2002::/16
        if (first == 0x20 && second == 0x02) {
            return true;
        }

        // Documentation range: 3fff::/20
        if (first == 0x3F
                && second == 0xFF
                && (bytes[2] & 0xF0) == 0x00) {
            return true;
        }

        return false;
    }

    private static boolean isJavaRestrictedAddress(byte[] bytes) {

        try {
            InetAddress address = InetAddress.getByAddress(bytes);

            return address.isAnyLocalAddress()
                    || address.isLoopbackAddress()
                    || address.isLinkLocalAddress()
                    || address.isSiteLocalAddress()
                    || address.isMulticastAddress();

        } catch (Exception exception) {
            return true;
        }
    }
}
