package com.example.tracking.dto.response;

import java.time.LocalDateTime;

// TODO: Épico 3 — implementado em SummaryService
public record JobSummaryDto(
        String jobKey,
        String displayName,
        Long lastExecutionId,
        String status,
        String normalizedStatus,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Long durationSeconds,
        boolean possibleStuck,
        boolean datasourceAvailable,
        int executionCount
) {}
