package com.chaossandbox.chaos;

import com.chaossandbox.entity.Sandbox;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ChaosEngineService {

    public Mono<Void> applyChaos(Sandbox sandbox) {

        // If chaos simulation is disabled, continue immediately
        if (!sandbox.isEnabled()) {
            return Mono.empty();
        }

        int latency = sandbox.getLatencyMs() == null
                ? 0 : sandbox.getLatencyMs();

        double failureRate = sandbox.getFailureRate() == null
                ? 0.0 : sandbox.getFailureRate();

        int timeout = sandbox.getTimeoutMs() == null
                ? 0 : sandbox.getTimeoutMs();

        // Apply artificial latency
        Mono<Void> latencySimulation = Mono.delay(
                Duration.ofMillis(latency)
        ).then();

        // Apply timeout simulation when configured
        if (timeout > 0) {

            latencySimulation = latencySimulation.timeout(
                    Duration.ofMillis(timeout),
                    Mono.error(
                            new ResponseStatusException(
                                    HttpStatus.GATEWAY_TIMEOUT,
                                    "Chaos Engine: Simulated API timeout"
                            )
                    )
            );
        }

        return latencySimulation.then(Mono.defer(() -> {

            // Random failure simulation
            double randomValue =
                    ThreadLocalRandom.current().nextDouble(100);

            if (randomValue < failureRate) {

                return Mono.error(
                        new ResponseStatusException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "Chaos Engine: Simulated API failure"
                        )
                );
            }

            return Mono.empty();
        }));
    }
}
