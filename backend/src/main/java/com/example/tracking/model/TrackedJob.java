package com.example.tracking.model;

public record TrackedJob(
        String key,
        String jobName,
        String displayName,
        String description,
        String datasourceKey,
        String tablePrefix,
        int stuckThresholdMinutes,
        int maxPeriodDays,
        boolean enabled
) {}
