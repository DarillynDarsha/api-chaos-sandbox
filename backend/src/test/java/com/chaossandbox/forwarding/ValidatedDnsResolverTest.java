package com.chaossandbox.forwarding;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.net.InetAddress;
import java.util.List;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ValidatedDnsResolverTest {

    private ValidatedDnsResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new ValidatedDnsResolver();
    }

    @Test
    void shouldResolveValidPublicIp() {

        List<InetAddress> addresses =
                resolver.resolve("8.8.8.8");

        assertNotNull(addresses);
        assertFalse(addresses.isEmpty());
        assertEquals("8.8.8.8",
                addresses.get(0).getHostAddress());
    }

    @Test
    void shouldRejectNullHostname() {

        assertThrows(
                IllegalArgumentException.class,
                () -> resolver.resolve(null)
        );
    }

    @Test
    void shouldRejectBlankHostname() {

        assertThrows(
                IllegalArgumentException.class,
                () -> resolver.resolve("   ")
        );
    }

    @Test
    void shouldRejectPrivateIp() {

        assertThrows(
                IllegalArgumentException.class,
                () -> resolver.resolve("192.168.1.1")
        );
    }

    @Test
    void shouldRejectLoopbackIp() {

        assertThrows(
                IllegalArgumentException.class,
                () -> resolver.resolve("127.0.0.1")
        );
    }

    @Test
    void shouldReuseCachedDnsResult() {

        List<InetAddress> first =
                resolver.resolve("8.8.8.8");

        List<InetAddress> second =
                resolver.resolve("8.8.8.8");

        assertSame(first, second);
    }

    @Test
    void shouldClearDnsCache() {

        resolver.resolve("8.8.8.8");

        resolver.clearCache();

        List<InetAddress> newResult =
                resolver.resolve("8.8.8.8");

        assertNotNull(newResult);
    }

    @Test
    void shouldRefreshExpiredCacheEntry() throws Exception {

        resolver.resolve("8.8.8.8");

        Field cacheField =
                ValidatedDnsResolver.class.getDeclaredField("cache");

        cacheField.setAccessible(true);

        @SuppressWarnings("unchecked")
        ConcurrentMap<String, Object> cache =
                (ConcurrentMap<String, Object>)
                        cacheField.get(resolver);

        Class<?> entryClass =
                Class.forName(
                        "com.chaossandbox.forwarding.ValidatedDnsResolver$CacheEntry"
                );

        Constructor<?> constructor =
                entryClass.getDeclaredConstructor(
                        List.class,
                        long.class
                );

        constructor.setAccessible(true);

        Object expiredEntry = constructor.newInstance(
                List.of(InetAddress.getByName("8.8.8.8")),
                System.nanoTime() - (6L * 60 * 1_000_000_000L)
        );

        cache.put("8.8.8.8", expiredEntry);

        List<InetAddress> refreshed =
                resolver.resolve("8.8.8.8");

        assertNotNull(refreshed);
        assertEquals(
                "8.8.8.8",
                refreshed.get(0).getHostAddress()
        );
        assertNotSame(expiredEntry, cache.get("8.8.8.8"));
    }

    @Test
    void shouldKeepCacheWithinMaximumSize() throws Exception {

        for (int i = 1; i <= 501; i++) {

            int secondOctet = (i - 1) / 254;
            int fourthOctet = ((i - 1) % 254) + 1;

            String ip = "8.8." + secondOctet + "." + fourthOctet;

            resolver.resolve(ip);
        }

        Field cacheField =
                ValidatedDnsResolver.class.getDeclaredField("cache");

        cacheField.setAccessible(true);

        @SuppressWarnings("unchecked")
        ConcurrentMap<String, Object> cache =
                (ConcurrentMap<String, Object>)
                        cacheField.get(resolver);

        assertTrue(cache.size() <= 500);
    }

    @Test
    void shouldPreventDnsRebindingThroughCachedValidatedAddress()
            throws Exception {

        AtomicInteger lookupCount = new AtomicInteger();

        InetAddress publicIp =
                InetAddress.getByName("8.8.8.8");

        InetAddress privateIp =
                InetAddress.getByName("127.0.0.1");

        ValidatedDnsResolver rebindingResolver =
                new ValidatedDnsResolver(hostname -> {

                    if (lookupCount.incrementAndGet() == 1) {
                        return new InetAddress[]{publicIp};
                    }

                    return new InetAddress[]{privateIp};
                });

        List<InetAddress> first =
                rebindingResolver.resolve("attacker.example");

        List<InetAddress> second =
                rebindingResolver.resolve("attacker.example");

        assertSame(first, second);

        assertEquals(1, lookupCount.get());

        assertEquals(
                "8.8.8.8",
                second.get(0).getHostAddress()
        );
    }

    @Test
    void shouldRejectPrivateIpAfterDnsCacheExpires()
            throws Exception {

        AtomicInteger lookupCount = new AtomicInteger();

        InetAddress publicIp =
                InetAddress.getByName("8.8.8.8");

        InetAddress privateIp =
                InetAddress.getByName("127.0.0.1");

        ValidatedDnsResolver rebindingResolver =
                new ValidatedDnsResolver(hostname -> {

                    if (lookupCount.incrementAndGet() == 1) {
                        return new InetAddress[]{publicIp};
                    }

                    return new InetAddress[]{privateIp};
                });

        rebindingResolver.resolve("attacker.example");

        Field cacheField =
                ValidatedDnsResolver.class.getDeclaredField("cache");

        cacheField.setAccessible(true);

        @SuppressWarnings("unchecked")
        ConcurrentMap<String, Object> cache =
                (ConcurrentMap<String, Object>)
                        cacheField.get(rebindingResolver);

        Class<?> entryClass =
                Class.forName(
                        "com.chaossandbox.forwarding.ValidatedDnsResolver$CacheEntry"
                );

        Constructor<?> constructor =
                entryClass.getDeclaredConstructor(
                        List.class,
                        long.class
                );

        constructor.setAccessible(true);

        Object expiredEntry = constructor.newInstance(
                List.of(publicIp),
                System.nanoTime() - (6L * 60 * 1_000_000_000L)
        );

        cache.put("attacker.example", expiredEntry);

        assertThrows(
                IllegalArgumentException.class,
                () -> rebindingResolver.resolve("attacker.example")
        );

        assertEquals(2, lookupCount.get());
    }
}
