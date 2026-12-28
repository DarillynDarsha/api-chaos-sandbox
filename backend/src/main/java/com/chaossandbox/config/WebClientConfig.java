package com.chaossandbox.config;

import com.chaossandbox.forwarding.PinnedAddressResolverGroup;

import io.netty.channel.ChannelOption;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.netty.Connection;
import reactor.netty.http.client.HttpClient;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.time.Duration;
import java.util.List;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient webClient() {

        HttpClient httpClient = HttpClient.create()
                .followRedirect(false)
                .option(
                        ChannelOption.CONNECT_TIMEOUT_MILLIS,
                        5000
                )
                .responseTimeout(
                        Duration.ofSeconds(15)
                );

        return WebClient.builder()
                .clientConnector(
                        new ReactorClientHttpConnector(httpClient)
                )
                .build();
    }

    public WebClient createPinnedWebClient(
            String hostname,
            List<InetAddress> addresses) {

        if (hostname == null || hostname.isBlank()
                || addresses == null || addresses.isEmpty()) {

            throw new IllegalArgumentException(
                    "Valid hostname and validated IP addresses are required"
            );
        }

        HttpClient httpClient = HttpClient.create()
                .followRedirect(false)

                // Use only previously validated DNS addresses.
                .resolver(
                        new PinnedAddressResolverGroup(
                                hostname,
                                addresses
                        )
                )

                // Log the actual connected remote IP.
                .doOnConnected(this::logRemoteAddress)

                .option(
                        ChannelOption.CONNECT_TIMEOUT_MILLIS,
                        5000
                )

                .responseTimeout(
                        Duration.ofSeconds(15)
                );

        return WebClient.builder()
                .clientConnector(
                        new ReactorClientHttpConnector(httpClient)
                )
                .build();
    }

    private void logRemoteAddress(Connection connection) {

        SocketAddress remoteAddress =
                connection.channel().remoteAddress();

        if (remoteAddress instanceof InetSocketAddress inetAddress) {

            InetAddress actualIp = inetAddress.getAddress();

            if (actualIp != null) {

                System.out.println(
                        "REMOTE CONNECTION IP: "
                                + actualIp.getHostAddress()
                                + " | Port: "
                                + inetAddress.getPort()
                );

            } else {

                System.out.println(
                        "REMOTE CONNECTION ADDRESS IS UNRESOLVED"
                );
            }

        } else {

            System.out.println(
                    "REMOTE CONNECTION ADDRESS: "
                            + remoteAddress
            );
        }
    }
}
