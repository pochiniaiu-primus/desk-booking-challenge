package com.serhiihonchar.deskbooking.common.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;

@Schema(description = "Standard API error response")
public record ApiErrorResponse(

        @Schema(description = "Time when the error occurred")
        Instant timestamp,

        @Schema(description = "HTTP status code", example = "400")
        int status,

        @Schema(description = "HTTP error reason", example = "Bad Request")
        String error,

        @Schema(description = "Human-readable error message", example = "Validation failed.")
        String message,

        @Schema(description = "Request path where the error occurred", example = "/api/desks/0")
        String path,

        @Schema(description = "Additional error details")
        List<String> details
) {

    public static ApiErrorResponse of(HttpStatus status, String message, String path) {
        return new ApiErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                path,
                List.of()
        );
    }

    public static ApiErrorResponse of(
            HttpStatus status,
            String message,
            String path,
            List<String> details
    ) {
        return new ApiErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                path,
                details
        );
    }
}
