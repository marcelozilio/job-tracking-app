package com.example.tracking.dto.response;

public record JobDto(
        String key,
        String jobName,
        String displayName,
        String description,
        boolean enabled
) {}
