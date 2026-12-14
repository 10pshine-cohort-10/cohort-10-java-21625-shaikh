package com.tenpearls.contactmanagement.common.response;

import java.time.Instant;
import java.util.Map;

/**
 * The JSON shape returned by the API whenever a request fails.
 *
 * @param timestamp        when the error happened
 * @param status           the HTTP status code, for example 404
 * @param error            the short HTTP reason, for example "Not Found"
 * @param message          a human-readable explanation
 * @param path             the URL that was requested
 * @param validationErrors field name to message, empty unless validation failed
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> validationErrors) {
}