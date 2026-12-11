package com.tenpearls.contactmanagement.common.controller;

import com.tenpearls.contactmanagement.common.response.HealthResponse;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * A tiny endpoint that tells callers the application is running.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);

    private final String applicationName;

    public HealthController(@Value("${spring.application.name}") String applicationName) {
        this.applicationName = applicationName;
    }

    /**
     * Called by Spring when a client sends GET /api/health.
     *
     * @return status "UP", the application name and the current time as JSON
     */
    @GetMapping
    public HealthResponse health() {
        log.debug("Health check requested");
        return new HealthResponse("UP", applicationName, Instant.now());
    }
}