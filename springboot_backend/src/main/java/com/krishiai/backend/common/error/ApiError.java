package com.krishiai.backend.common.error;

import java.time.Instant;
import java.util.List;

public record ApiError(
        Instant timestamp,
        int status,
        String code,
        String message,
        String detail,
        String path,
        List<String> details
) {
    public static ApiError of(int status, String code, String message, String path, List<String> details) {
        return new ApiError(Instant.now(), status, code, message, message, path, details == null ? List.of() : details);
    }
}
