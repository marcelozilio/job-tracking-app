package com.example.tracking.dto.response;

import java.time.LocalDateTime;
import java.util.List;

// TODO: Épico 3 — implementado em TrackingService
public record ExecutionDetailDto(
        Long jobExecutionId,
        Long jobInstanceId,
        String jobName,
        String displayName,
        String status,
        String normalizedStatus,
        String exitCode,
        String exitMessage,
        LocalDateTime createTime,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Long durationSeconds,
        LocalDateTime lastUpdated,
        boolean possibleStuck,
        List<StepExecutionDto> steps
) {}
