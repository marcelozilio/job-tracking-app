package com.example.tracking.service;

import com.example.tracking.datasource.DataSourceRegistry;
import com.example.tracking.dto.response.JobDto;
import com.example.tracking.dto.response.JobSummaryDto;
import com.example.tracking.exception.DatasourceUnavailableException;
import com.example.tracking.model.NormalizedStatus;
import com.example.tracking.model.TrackedJob;
import com.example.tracking.repository.JobExecutionRepository;
import com.example.tracking.repository.JobExecutionRepository.JobExecutionRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SummaryServiceTest {

    @Mock private JobService jobService;
    @Mock private DataSourceRegistry registry;
    @Mock private JobExecutionRepository executionRepository;
    @Mock private StatusMapper statusMapper;
    @Mock private NamedParameterJdbcTemplate template;

    @InjectMocks
    private SummaryService service;

    private static final TrackedJob JOB_A = new TrackedJob(
            "job-a", "jobA", "Job A", "desc", "dsA", "BATCH_", 60, 31, true);

    private static final TrackedJob JOB_B = new TrackedJob(
            "job-b", "jobB", "Job B", "desc", "dsB", "BATCH_", 60, 31, true);

    @BeforeEach
    void setUp() {
        when(statusMapper.normalize(anyString())).thenReturn(NormalizedStatus.SUCCESS);
        when(statusMapper.calculateDurationSeconds(any(), any())).thenReturn(60L);
        when(statusMapper.isPossibleStuck(any(), any(), any(), anyInt())).thenReturn(false);
    }

    @Test
    void getSummary_withNullJobKeys_usesAllActiveJobs() {
        when(jobService.listActiveJobs()).thenReturn(List.of(
                new JobDto("job-a", "jobA", "Job A", "desc", true),
                new JobDto("job-b", "jobB", "Job B", "desc", true)
        ));
        when(jobService.findByKey("job-a")).thenReturn(JOB_A);
        when(jobService.findByKey("job-b")).thenReturn(JOB_B);
        when(registry.get("dsA")).thenReturn(template);
        when(registry.get("dsB")).thenReturn(template);
        when(executionRepository.findLastByJobNameAndDate(any(), any(), any(), any(), any()))
                .thenReturn(Optional.empty());
        when(executionRepository.countByJobNameAndDate(any(), any(), any(), any(), any()))
                .thenReturn(0);

        List<JobSummaryDto> result = service.getSummary(LocalDate.of(2026, 1, 1), null);

        assertThat(result).hasSize(2);
        verify(jobService).listActiveJobs();
    }

    @Test
    void getSummary_withEmptyJobKeys_usesAllActiveJobs() {
        when(jobService.listActiveJobs()).thenReturn(List.of());

        List<JobSummaryDto> result = service.getSummary(LocalDate.of(2026, 1, 1), List.of());

        assertThat(result).isEmpty();
        verify(jobService).listActiveJobs();
    }

    @Test
    void getSummary_withSpecificJobKeys_usesOnlyThoseJobs() {
        when(jobService.findByKey("job-a")).thenReturn(JOB_A);
        when(registry.get("dsA")).thenReturn(template);
        when(executionRepository.findLastByJobNameAndDate(any(), any(), any(), any(), any()))
                .thenReturn(Optional.empty());
        when(executionRepository.countByJobNameAndDate(any(), any(), any(), any(), any()))
                .thenReturn(0);

        List<JobSummaryDto> result = service.getSummary(LocalDate.of(2026, 1, 1), List.of("job-a"));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).jobKey()).isEqualTo("job-a");
        verify(jobService, never()).listActiveJobs();
    }

    @Test
    void getSummary_whenExecutionExistsForDay_populatesLastExecution() {
        when(jobService.findByKey("job-a")).thenReturn(JOB_A);
        when(registry.get("dsA")).thenReturn(template);

        JobExecutionRow row = new JobExecutionRow();
        row.jobExecutionId = 42L;
        row.status         = "COMPLETED";
        row.startTime      = LocalDateTime.now().minusMinutes(5);
        row.endTime        = LocalDateTime.now();

        when(executionRepository.findLastByJobNameAndDate(any(), any(), any(), any(), any()))
                .thenReturn(Optional.of(row));
        when(executionRepository.countByJobNameAndDate(any(), any(), any(), any(), any()))
                .thenReturn(3);

        JobSummaryDto dto = service.getSummary(LocalDate.of(2026, 1, 1), List.of("job-a")).get(0);

        assertThat(dto.lastExecutionId()).isEqualTo(42L);
        assertThat(dto.executionCount()).isEqualTo(3);
        assertThat(dto.datasourceAvailable()).isTrue();
        assertThat(dto.jobKey()).isEqualTo("job-a");
        assertThat(dto.displayName()).isEqualTo("Job A");
    }

    @Test
    void getSummary_whenNoExecutionForDay_returnsNullLastExecution() {
        when(jobService.findByKey("job-a")).thenReturn(JOB_A);
        when(registry.get("dsA")).thenReturn(template);
        when(executionRepository.findLastByJobNameAndDate(any(), any(), any(), any(), any()))
                .thenReturn(Optional.empty());
        when(executionRepository.countByJobNameAndDate(any(), any(), any(), any(), any()))
                .thenReturn(0);

        JobSummaryDto dto = service.getSummary(LocalDate.of(2026, 1, 1), List.of("job-a")).get(0);

        assertThat(dto.lastExecutionId()).isNull();
        assertThat(dto.status()).isNull();
        assertThat(dto.executionCount()).isEqualTo(0);
        assertThat(dto.datasourceAvailable()).isTrue();
    }

    @Test
    void getSummary_whenDatasourceUnavailable_returnsDegradedEntryWithoutThrowing() {
        when(jobService.findByKey("job-a")).thenReturn(JOB_A);
        when(registry.get("dsA")).thenThrow(new DatasourceUnavailableException("Datasource não configurado: dsA"));

        List<JobSummaryDto> result = service.getSummary(LocalDate.of(2026, 1, 1), List.of("job-a"));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).datasourceAvailable()).isFalse();
        assertThat(result.get(0).lastExecutionId()).isNull();
        assertThat(result.get(0).executionCount()).isEqualTo(0);
        assertThat(result.get(0).possibleStuck()).isFalse();
    }

    @Test
    void getSummary_datasourceQueryUsesDateBoundaries() {
        when(jobService.findByKey("job-a")).thenReturn(JOB_A);
        when(registry.get("dsA")).thenReturn(template);
        when(executionRepository.findLastByJobNameAndDate(any(), any(), any(), any(), any()))
                .thenReturn(Optional.empty());
        when(executionRepository.countByJobNameAndDate(any(), any(), any(), any(), any()))
                .thenReturn(0);

        LocalDate date = LocalDate.of(2026, 3, 15);
        service.getSummary(date, List.of("job-a"));

        LocalDateTime expectedStart = date.atStartOfDay();
        LocalDateTime expectedEnd   = date.plusDays(1).atStartOfDay();
        verify(executionRepository).findLastByJobNameAndDate(
                any(), any(), any(), eq(expectedStart), eq(expectedEnd));
    }
}
