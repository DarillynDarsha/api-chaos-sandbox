package com.chaossandbox.forwarding;

import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class ValidatedDnsResolver {

    private static final long CACHE_TTL_NANOS =
            5L * 60 * 1_000_000_000L;

    private static final int MAX_CACHE_SIZE = 500;

    private final ConcurrentMap<String, CacheEntry> cache =
            new ConcurrentHashMap<>();

    private final DnsLookup dnsLookup;

    public ValidatedDnsResolver() {
        this(InetAddress::getAllByName);
    }

    ValidatedDnsResolver(DnsLookup dnsLookup) {
        this.dnsLookup = dnsLookup;
    }

    @FunctionalInterface
    interface DnsLookup {
        InetAddress[] lookup(String hostname) throws UnknownHostException;
    }

    public List<InetAddress> resolve(String hostname) {

        if (hostname == null || hostname.isBlank()) {
            throw new IllegalArgumentException(
                    "Hostname cannot be empty");
        }

        String normalizedHost =
                hostname.trim().toLowerCase(Locale.ROOT);

        long currentTime = System.nanoTime();

        CacheEntry entry = cache.compute(
                normalizedHost,
                (host, existing) -> {

                    if (existing != null
                            && !isExpired(existing, currentTime)) {
                        return existing;
                    }

                    return new CacheEntry(
                            resolveAndValidate(host),
                            System.nanoTime()
                    );
                }
        );

        cleanupExpiredEntries();
        enforceCacheLimit();

        return entry.addresses();
    }

    private List<InetAddress> resolveAndValidate(String hostname) {

        try {

            InetAddress[] addresses = dnsLookup.lookup(hostname);

            if (addresses.length == 0) {
                throw new IllegalArgumentException(
                        "Hostname has no resolved IP addresses");
            }

            for (InetAddress address : addresses) {

                if (IpAddressSafety.isUnsafe(address)) {
                    throw new IllegalArgumentException(
                            "DNS resolution returned a restricted IP address");
                }
            }

            return List.copyOf(Arrays.asList(addresses));

        } catch (UnknownHostException exception) {

            throw new IllegalArgumentException(
                    "Unable to resolve target hostname");
        }
    }

    private boolean isExpired(
            CacheEntry entry,
            long currentTime) {

        return currentTime - entry.cachedAtNanos()
                >= CACHE_TTL_NANOS;
    }

    private void cleanupExpiredEntries() {

        long currentTime = System.nanoTime();

        cache.entrySet().removeIf(
                entry -> isExpired(entry.getValue(), currentTime)
        );
    }

    private void enforceCacheLimit() {

        while (cache.size() > MAX_CACHE_SIZE) {

            String oldestHost = null;
            long oldestTimestamp = Long.MAX_VALUE;

            for (var entry : cache.entrySet()) {

                long timestamp =
                        entry.getValue().cachedAtNanos();

                if (timestamp < oldestTimestamp) {
                    oldestTimestamp = timestamp;
                    oldestHost = entry.getKey();
                }
            }

            if (oldestHost == null) {
                break;
            }

            cache.remove(oldestHost);
        }
    }

    public void clearCache() {
        cache.clear();
    }

    private record CacheEntry(
            List<InetAddress> addresses,
            long cachedAtNanos
    ) {
    }
}
