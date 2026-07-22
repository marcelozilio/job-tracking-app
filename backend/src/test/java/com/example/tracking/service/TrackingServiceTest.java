package com.example.tracking.service;

import com.example.tracking.datasource.DataSourceRegistry;
import com.example.tracking.dto.response.ExecutionDetailDto;
import com.example.tracking.dto.response.JobExecutionDto;
import com.example.tracking.dto.response.PagedResponse;
import com.example.tracking.dto.response.StepExecutionDto;
import com.example.tracking.exception.InvalidDateRangeException;
import com.example.tracking.exception.JobNotFoundException;
import com.example.tracking.model.NormalizedStatus;
import com.example.tracking.model.TrackedJob;
import com.example.tracking.repository.JobExecutionRepository;
import com.example.tracking.repository.JobExecutionRepository.JobExecutionRow;
import com.example.tracking.repository.StepExecutionRepository;
import com.example.tracking.repository.StepExecutionRepository.StepExecutionRow;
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
class TrackingServiceTest {

    @Mock private JobService jobService;
    @Mock private DataSourceRegistry registry;
    @Mock private JobExecutionRepository executionRepository;
    @Mock private StepExecutionRepository stepRepository;
    @Mock private StatusMapper statusMapper;
    @Mock private NamedParameterJdbcTemplate template;

    @InjectMocks
    private TrackingService service;

    private static final TrackedJob JOB = new TrackedJob(
            "import-customers", "importCustomersJob", "Importação de Clientes",
            "desc", "customer", "BATCH_", 60, 31, true
    );

    @BeforeEach
    void setUp() {
        when(jobService.findByKey("import-customers")).thenReturn(JOB);
        when(registry.get("customer")).thenReturn(template);
        when(statusMapper.normalize(anyString())).thenReturn(NormalizedStatus.SUCCESS);
        when(statusMapper.truncateExitMessage(any())).thenAnswer(inv -> inv.getArgument(0));
        when(statusMapper.calculateDurationSeconds(any(), any())).thenReturn(120L);
        when(statusMapper.isPossibleStuck(any(), any(), any(), anyInt())).thenReturn(false);
    }

    // ---- listExecutions ----

    @Test
    void listExecutions_returnsPagedResults() {
        when(executionRepository.countByJobNameAndPeriod(any(), any(), any(), any(), any()))
                .thenReturn(1);
        when(executionRepository.findByJobNameAndPeriod(any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(List.of(executionRow(1L, "COMPLETED")));

        PagedResponse<JobExecutionDto> result = service.listExecutions(
                "import-customers", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 5), 0, 20);

        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).jobExecutionId()).isEqualTo(1L);
        assertThat(result.content().get(0).displayName()).isEqualTo("Importação de Clientes");
        assertThat(result.page()).isEqualTo(0);
        assertThat(result.size()).isEqualTo(20);
    }

    @Test
    void listExecutions_passesCorrectOffsetToRepository() {
        when(executionRepository.countByJobNameAndPeriod(any(), any(), any(), any(), any()))
                .thenReturn(100);
        when(executionRepository.findByJobNameAndPeriod(any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(List.of());

        service.listExecutions("import-customers", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 5), 2, 10);

        verify(executionRepository).findByJobNameAndPeriod(any(), any(), any(), any(), any(), eq(20), eq(10));
    }

    @Test
    void listExecutions_endDateIsInclusiveConvertedToExclusiveInternally() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end   = LocalDate.of(2026, 1, 31);

        when(executionRepository.countByJobNameAndPeriod(any(), any(), any(), any(), any())).thenReturn(0);
        when(executionRepository.findByJobNameAndPeriod(any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(List.of());

        service.listExecutions("import-customers", start, end, 0, 20);

        LocalDateTime expectedEnd = LocalDate.of(2026, 2, 1).atStartOfDay();
        verify(executionRepository).countByJobNameAndPeriod(any(), any(), any(), any(), eq(expectedEnd));
    }

    @Test
    void listExecutions_throwsWhenEndDateBeforeStartDate() {
        assertThatThrownBy(() ->
                service.listExecutions("import-customers",
                        LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 5), 0, 20))
                .isInstanceOf(InvalidDateRangeException.class)
                .hasMessageContaining("endDate");
    }

    @Test
    void listExecutions_throwsWhenPeriodExceedsMaxDays() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end   = start.plusDays(32); // max is 31

        assertThatThrownBy(() ->
                service.listExecutions("import-customers", start, end, 0, 20))
                .isInstanceOf(InvalidDateRangeException.class)
                .hasMessageContaining("31");
    }

    @Test
    void listExecutions_allowsExactlyMaxPeriodDays() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end   = start.plusDays(31);

        when(executionRepository.countByJobNameAndPeriod(any(), any(), any(), any(), any())).thenReturn(0);
        when(executionRepository.findByJobNameAndPeriod(any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(List.of());

        assertThatCode(() -> service.listExecutions("import-customers", start, end, 0, 20))
                .doesNotThrowAnyException();
    }

    // ---- getExecutionDetail ----

    @Test
    void getExecutionDetail_returnsDetailWithSteps() {
        when(executionRepository.findByIdAndJobName(any(), any(), eq(10L), any()))
                .thenReturn(Optional.of(executionRow(10L, "COMPLETED")));
        when(stepRepository.findByJobExecutionId(any(), any(), eq(10L)))
                .thenReturn(List.of(stepRow(1L, 10L), stepRow(2L, 10L)));

        ExecutionDetailDto detail = service.getExecutionDetail("import-customers", 10L);

        assertThat(detail.jobExecutionId()).isEqualTo(10L);
        assertThat(detail.displayName()).isEqualTo("Importação de Clientes");
        assertThat(detail.steps()).hasSize(2);
    }

    @Test
    void getExecutionDetail_throwsWhenExecutionNotFound() {
        when(executionRepository.findByIdAndJobName(any(), any(), eq(99L), any()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getExecutionDetail("import-customers", 99L))
                .isInstanceOf(JobNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ---- listSteps ----

    @Test
    void listSteps_returnsStepsForExecution() {
        when(executionRepository.findByIdAndJobName(any(), any(), eq(10L), any()))
                .thenReturn(Optional.of(executionRow(10L, "COMPLETED")));
        when(stepRepository.findByJobExecutionId(any(), any(), eq(10L)))
                .thenReturn(List.of(stepRow(1L, 10L), stepRow(2L, 10L)));

        List<StepExecutionDto> steps = service.listSteps("import-customers", 10L);

        assertThat(steps).hasSize(2);
        assertThat(steps.get(0).stepExecutionId()).isEqualTo(1L);
    }

    @Test
    void listSteps_throwsWhenExecutionNotFound() {
        when(executionRepository.findByIdAndJobName(any(), any(), eq(99L), any()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listSteps("import-customers", 99L))
                .isInstanceOf(JobNotFoundException.class);
    }

    @Test
    void listSteps_returnsEmptyListWhenNoSteps() {
        when(executionRepository.findByIdAndJobName(any(), any(), eq(10L), any()))
                .thenReturn(Optional.of(executionRow(10L, "COMPLETED")));
        when(stepRepository.findByJobExecutionId(any(), any(), eq(10L)))
                .thenReturn(List.of());

        assertThat(service.listSteps("import-customers", 10L)).isEmpty();
    }

    // ---- helpers ----

    private static JobExecutionRow executionRow(Long id, String status) {
        JobExecutionRow row = new JobExecutionRow();
        row.jobExecutionId = id;
        row.jobInstanceId  = 1L;
        row.jobName        = "importCustomersJob";
        row.status         = status;
        row.exitCode       = "COMPLETED";
        row.createTime     = LocalDateTime.now().minusMinutes(10);
        row.startTime      = LocalDateTime.now().minusMinutes(9);
        row.endTime        = LocalDateTime.now().minusMinutes(1);
        row.lastUpdated    = LocalDateTime.now();
        return row;
    }

    private static StepExecutionRow stepRow(Long stepId, Long execId) {
        StepExecutionRow row = new StepExecutionRow();
        row.stepExecutionId  = stepId;
        row.jobExecutionId   = execId;
        row.stepName         = "step" + stepId;
        row.status           = "COMPLETED";
        row.exitCode         = "COMPLETED";
        row.startTime        = LocalDateTime.now().minusMinutes(8);
        row.endTime          = LocalDateTime.now().minusMinutes(2);
        return row;
    }
}
