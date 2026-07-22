package com.example.tracking.service;

import com.example.tracking.model.NormalizedStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Component
public class StatusMapper {

    private static final int EXIT_MESSAGE_MAX_LENGTH = 500;

    public NormalizedStatus normalize(String batchStatus) {
        return NormalizedStatus.fromBatchStatus(batchStatus);
    }

    public boolean isPossibleStuck(String status,
                                   LocalDateTime startTime,
                                   LocalDateTime endTime,
                                   int thresholdMinutes) {
        if (!"STARTED".equalsIgnoreCase(status)) return false;
        if (startTime == null || endTime != null) return false;
        long elapsedMinutes = ChronoUnit.MINUTES.between(startTime, LocalDateTime.now());
        return elapsedMinutes > thresholdMinutes;
    }

    public Long calculateDurationSeconds(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null) return null;
        LocalDateTime end = (endTime != null) ? endTime : LocalDateTime.now();
        return ChronoUnit.SECONDS.between(startTime, end);
    }

    public String truncateExitMessage(String exitMessage) {
        if (exitMessage == null || exitMessage.length() <= EXIT_MESSAGE_MAX_LENGTH) {
            return exitMessage;
        }
        return exitMessage.substring(0, EXIT_MESSAGE_MAX_LENGTH) + "...";
    }
}
