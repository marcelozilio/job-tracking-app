package com.example.tracking.dto.response;

import java.time.LocalDateTime;

public record ApiErrorDto(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path
) {}
