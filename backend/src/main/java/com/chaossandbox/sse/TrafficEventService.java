package com.chaossandbox.sse;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class TrafficEventService {

    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<SseEmitter>> userEmitters =
            new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long userId) {

        SseEmitter emitter = new SseEmitter(0L);

        CopyOnWriteArrayList<SseEmitter> emitters =
                userEmitters.computeIfAbsent(
                        userId,
                        id -> new CopyOnWriteArrayList<>()
                );

        emitters.add(emitter);

        Runnable cleanup = () -> {
            emitters.remove(emitter);

            if (emitters.isEmpty()) {
                userEmitters.remove(userId, emitters);
            }
        };

        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(error -> cleanup.run());

        try {
            emitter.send(
                    SseEmitter.event()
                            .name("connected")
                            .data("Connected to your API Traffic Stream")
            );
        } catch (IOException exception) {
            cleanup.run();
        }

        return emitter;
    }

    public void publish(Long userId, String eventName, Object data) {

        List<SseEmitter> emitters = userEmitters.get(userId);

        if (emitters == null) {
            return;
        }

        for (SseEmitter emitter : emitters) {

            try {
                emitter.send(
                        SseEmitter.event()
                                .name(eventName)
                                .data(data)
                );

            } catch (IOException | IllegalStateException exception) {
                emitters.remove(emitter);
            }
        }

        if (emitters.isEmpty()) {
            userEmitters.remove(userId, emitters);
        }
    }
}
