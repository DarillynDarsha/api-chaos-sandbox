package com.chaossandbox.forwarding;

import io.netty.resolver.AddressResolver;
import io.netty.resolver.AddressResolverGroup;
import io.netty.resolver.AbstractAddressResolver;
import io.netty.util.concurrent.EventExecutor;
import io.netty.util.concurrent.Promise;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;

public class PinnedAddressResolverGroup
        extends AddressResolverGroup<InetSocketAddress> {

    private final String hostname;
    private final List<InetAddress> addresses;

    public PinnedAddressResolverGroup(
            String hostname,
            List<InetAddress> addresses) {

        if (hostname == null || hostname.isBlank()
                || addresses == null || addresses.isEmpty()) {

            throw new IllegalArgumentException(
                    "Valid hostname and IP addresses are required");
        }

        this.hostname = hostname.toLowerCase();
        this.addresses = List.copyOf(addresses);
    }

    @Override
    protected AddressResolver<InetSocketAddress> newResolver(
            EventExecutor executor) {

        return new AbstractAddressResolver<InetSocketAddress>(
                executor,
                InetSocketAddress.class) {

            @Override
            protected boolean doIsResolved(
                    InetSocketAddress address) {

                return !address.isUnresolved();
            }

            @Override
            protected void doResolve(
                    InetSocketAddress address,
                    Promise<InetSocketAddress> promise) {

                if (!isAllowedHost(address)) {

                    promise.setFailure(
                            new IllegalArgumentException(
                                    "Unapproved hostname"));

                    return;
                }

                InetAddress selectedAddress = addresses.get(0);

                System.out.println(
                        "DNS PINNING ACTIVE | Host: "
                                + hostname
                                + " | IP: "
                                + selectedAddress.getHostAddress()
                );

                promise.setSuccess(
                        new InetSocketAddress(
                                selectedAddress,
                                address.getPort()
                        )
                );
            }

            @Override
            protected void doResolveAll(
                    InetSocketAddress address,
                    Promise<List<InetSocketAddress>> promise) {

                if (!isAllowedHost(address)) {

                    promise.setFailure(
                            new IllegalArgumentException(
                                    "Unapproved hostname"));

                    return;
                }

                List<InetSocketAddress> resolved =
                        new ArrayList<>();

                for (InetAddress ip : addresses) {

                    resolved.add(
                            new InetSocketAddress(
                                    ip,
                                    address.getPort()
                            )
                    );
                }

                System.out.println(
                        "DNS PINNING ACTIVE | Resolving all "
                                + addresses.size()
                                + " validated IP addresses for: "
                                + hostname
                );

                for (InetAddress ip : addresses) {

                    System.out.println(
                            "Validated IP: "
                                    + ip.getHostAddress()
                    );
                }

                promise.setSuccess(resolved);
            }

            private boolean isAllowedHost(
                    InetSocketAddress address) {

                return address != null
                        && address.isUnresolved()
                        && address.getHostString()
                                .equalsIgnoreCase(hostname);
            }
        };
    }
}
