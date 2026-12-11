package com.tenpearls.contactmanagement.common.response;

import java.time.Instant;

/**
 * The JSON shape returned by the health endpoint.
 *
 * @param status      "UP" while the application is running
 * @param application the application name from application.properties
 * @param timestamp   when the check was answered
 */
public record HealthResponse(String status, String application, Instant timestamp) {
}