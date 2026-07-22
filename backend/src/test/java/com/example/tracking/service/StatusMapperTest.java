package com.example.tracking.service;

import com.example.tracking.model.NormalizedStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class StatusMapperTest {

    private StatusMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new StatusMapper();
    }

    @ParameterizedTest
    @CsvSource({
        "COMPLETED, SUCCESS",
        "FAILED,    ERROR",
        "STARTED,   RUNNING",
        "STARTING,  RUNNING",
        "STOPPING,  RUNNING",
        "STOPPED,   STOPPED",
        "ABANDONED, ABANDONED",
        "UNKNOWN,   UNKNOWN",
        "ANYTHING,  UNKNOWN",
    })
    void normalize_mapsCorrectly(String batchStatus, NormalizedStatus expected) {
        assertThat(mapper.normalize(batchStatus)).isEqualTo(expected);
    }

    @Test
    void normalize_nullReturnsUnknown() {
        assertThat(mapper.normalize(null)).isEqualTo(NormalizedStatus.UNKNOWN);
    }

    @Test
    void isPossibleStuck_returnsTrueWhenThresholdExceeded() {
        LocalDateTime start = LocalDateTime.now().minusMinutes(90);
        assertThat(mapper.isPossibleStuck("STARTED", start, null, 60)).isTrue();
    }

    @Test
    void isPossibleStuck_returnsFalseWhenUnderThreshold() {
        LocalDateTime start = LocalDateTime.now().minusMinutes(30);
        assertThat(mapper.isPossibleStuck("STARTED", start, null, 60)).isFalse();
    }

    @Test
    void isPossibleStuck_returnsFalseWhenEndTimePresent() {
        LocalDateTime start = LocalDateTime.now().minusMinutes(90);
        LocalDateTime end = LocalDateTime.now().minusMinutes(10);
        assertThat(mapper.isPossibleStuck("STARTED", start, end, 60)).isFalse();
    }

    @Test
    void isPossibleStuck_returnsFalseWhenNotStarted() {
        LocalDateTime start = LocalDateTime.now().minusMinutes(90);
        assertThat(mapper.isPossibleStuck("FAILED", start, null, 60)).isFalse();
    }

    @Test
    void calculateDurationSeconds_withBothTimes() {
        LocalDateTime start = LocalDateTime.now().minusSeconds(120);
        LocalDateTime end = LocalDateTime.now();
        assertThat(mapper.calculateDurationSeconds(start, end)).isEqualTo(120L);
    }

    @Test
    void calculateDurationSeconds_withNullEndUsesNow() {
        LocalDateTime start = LocalDateTime.now().minusSeconds(60);
        Long duration = mapper.calculateDurationSeconds(start, null);
        assertThat(duration).isBetween(59L, 62L);
    }

    @Test
    void calculateDurationSeconds_withNullStartReturnsNull() {
        assertThat(mapper.calculateDurationSeconds(null, null)).isNull();
    }

    @Test
    void truncateExitMessage_shortMessageUnchanged() {
        String msg = "Short message";
        assertThat(mapper.truncateExitMessage(msg)).isEqualTo(msg);
    }

    @Test
    void truncateExitMessage_longMessageTruncated() {
        String msg = "x".repeat(600);
        String result = mapper.truncateExitMessage(msg);
        assertThat(result).hasSize(503).endsWith("...");
    }

    @Test
    void truncateExitMessage_nullReturnsNull() {
        assertThat(mapper.truncateExitMessage(null)).isNull();
    }
}
