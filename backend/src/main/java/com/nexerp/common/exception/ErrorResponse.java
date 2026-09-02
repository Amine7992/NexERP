package com.nexerp.common.exception;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String message,
        List<String> errors
) {
    public static ErrorResponse of(int status, String code, String message, List<String> errors) {
        return new ErrorResponse(Instant.now(), status, code, message, errors);
    }
}
