package com.example.tracking.dto.response;

import java.time.LocalDateTime;

// TODO: Épico 3 — implementado em TrackingService
public record StepExecutionDto(
        Long stepExecutionId,
        String stepName,
        String status,
        String normalizedStatus,
        String exitCode,
        String exitMessage,
        long readCount,
        long writeCount,
        long commitCount,
        long rollbackCount,
        long readSkipCount,
        long processSkipCount,
        long writeSkipCount,
        long filterCount,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Long durationSeconds
) {}
