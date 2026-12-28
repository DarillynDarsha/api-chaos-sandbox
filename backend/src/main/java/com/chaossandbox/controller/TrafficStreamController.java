package com.chaossandbox.controller;

import com.chaossandbox.entity.User;
import com.chaossandbox.repository.UserRepository;
import com.chaossandbox.sse.TrafficEventService;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/traffic")
public class TrafficStreamController {

    private final TrafficEventService trafficEventService;
    private final UserRepository userRepository;

    public TrafficStreamController(
            TrafficEventService trafficEventService,
            UserRepository userRepository) {

        this.trafficEventService = trafficEventService;
        this.userRepository = userRepository;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeToTraffic() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().equals("anonymousUser")) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        User currentUser = userRepository
                .findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"
                ));

        return trafficEventService.subscribe(currentUser.getId());
    }
}
