package com.chaossandbox.forwarding;

import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;

@Component
public class TargetUrlValidator {

    public void validate(String targetUrl) {

        if (targetUrl == null || targetUrl.isBlank()) {
            throw new IllegalArgumentException(
                    "Target API URL is required");
        }

        try {

            URI uri = URI.create(targetUrl.trim());

            String scheme = uri.getScheme();
            String host = uri.getHost();

            if (scheme == null
                    || (!scheme.equalsIgnoreCase("http")
                    && !scheme.equalsIgnoreCase("https"))) {

                throw new IllegalArgumentException(
                        "Only HTTP and HTTPS URLs are allowed");
            }

            if (host == null || host.isBlank()) {

                throw new IllegalArgumentException(
                        "Invalid target API hostname");
            }

            if (uri.getUserInfo() != null) {

                throw new IllegalArgumentException(
                        "Credentials in target URLs are not allowed");
            }

            if (uri.getRawFragment() != null) {

                throw new IllegalArgumentException(
                        "URL fragments are not allowed");
            }

            int port = uri.getPort();

            if (port != -1 && (port < 1 || port > 65535)) {

                throw new IllegalArgumentException(
                        "Invalid target API port");
            }

            String normalizedHost =
                    host.toLowerCase(Locale.ROOT);

            if (normalizedHost.equals("localhost")
                    || normalizedHost.endsWith(".localhost")
                    || normalizedHost.equals("metadata.google.internal")
                    || normalizedHost.equals("metadata")) {

                throw new IllegalArgumentException(
                        "Private or restricted hosts are not allowed");
            }

            InetAddress[] addresses =
                    InetAddress.getAllByName(host);

            if (addresses.length == 0) {

                throw new IllegalArgumentException(
                        "Target hostname has no valid IP addresses");
            }

            for (InetAddress address : addresses) {

                if (IpAddressSafety.isUnsafe(address)) {

                    throw new IllegalArgumentException(
                            "Private, reserved or internal IP addresses are not allowed");
                }
            }

        } catch (UnknownHostException exception) {

            throw new IllegalArgumentException(
                    "Target API hostname could not be resolved");

        } catch (IllegalArgumentException exception) {

            throw exception;
        }
    }
}
