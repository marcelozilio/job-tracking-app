package com.example.tracking.service;

import com.example.tracking.datasource.DataSourceRegistry;
import com.example.tracking.dto.response.ExecutionDetailDto;
import com.example.tracking.dto.response.JobExecutionDto;
import com.example.tracking.dto.response.PagedResponse;
import com.example.tracking.dto.response.StepExecutionDto;
import com.example.tracking.exception.InvalidDateRangeException;
import com.example.tracking.exception.JobNotFoundException;
import com.example.tracking.model.TrackedJob;
import com.example.tracking.repository.JobExecutionRepository;
import com.example.tracking.repository.JobExecutionRepository.JobExecutionRow;
import com.example.tracking.repository.StepExecutionRepository;
import com.example.tracking.repository.StepExecutionRepository.StepExecutionRow;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class TrackingService {

    private final JobService jobService;
    private final DataSourceRegistry registry;
    private final JobExecutionRepository executionRepository;
    private final StepExecutionRepository stepRepository;
    private final StatusMapper statusMapper;

    public TrackingService(JobService jobService,
                           DataSourceRegistry registry,
                           JobExecutionRepository executionRepository,
                           StepExecutionRepository stepRepository,
                           StatusMapper statusMapper) {
        this.jobService = jobService;
        this.registry = registry;
        this.executionRepository = executionRepository;
        this.stepRepository = stepRepository;
        this.statusMapper = statusMapper;
    }

    public PagedResponse<JobExecutionDto> listExecutions(String jobKey,
                                                          LocalDate startDate,
                                                          LocalDate endDate,
                                                          int page,
                                                          int size) {
        TrackedJob job = jobService.findByKey(jobKey);
        validatePeriod(job, startDate, endDate);

        NamedParameterJdbcTemplate template = registry.get(job.datasourceKey());
        LocalDateTime startDt = startDate.atStartOfDay();
        LocalDateTime endDt   = endDate.plusDays(1).atStartOfDay();

        int total = executionRepository.countByJobNameAndPeriod(
                template, job.tablePrefix(), job.jobName(), startDt, endDt);

        List<JobExecutionRow> rows = executionRepository.findByJobNameAndPeriod(
                template, job.tablePrefix(), job.jobName(), startDt, endDt, page * size, size);

        List<JobExecutionDto> content = rows.stream()
                .map(row -> toJobExecutionDto(row, job))
                .toList();

        return new PagedResponse<>(content, page, size, total);
    }

    public ExecutionDetailDto getExecutionDetail(String jobKey, Long jobExecutionId) {
        TrackedJob job = jobService.findByKey(jobKey);
        NamedParameterJdbcTemplate template = registry.get(job.datasourceKey());

        JobExecutionRow row = executionRepository
                .findByIdAndJobName(template, job.tablePrefix(), jobExecutionId, job.jobName())
                .orElseThrow(() -> new JobNotFoundException(
                        "Execução não encontrada: jobKey=" + jobKey + ", id=" + jobExecutionId));

        List<StepExecutionDto> steps = listStepsFor(template, job, jobExecutionId);
        return toExecutionDetailDto(row, job, steps);
    }

    public List<StepExecutionDto> listSteps(String jobKey, Long jobExecutionId) {
        TrackedJob job = jobService.findByKey(jobKey);
        NamedParameterJdbcTemplate template = registry.get(job.datasourceKey());

        executionRepository
                .findByIdAndJobName(template, job.tablePrefix(), jobExecutionId, job.jobName())
                .orElseThrow(() -> new JobNotFoundException(
                        "Execução não encontrada: jobKey=" + jobKey + ", id=" + jobExecutionId));

        return listStepsFor(template, job, jobExecutionId);
    }

    // -------------------------------------------------------------------------

    private List<StepExecutionDto> listStepsFor(NamedParameterJdbcTemplate template,
                                                 TrackedJob job,
                                                 Long jobExecutionId) {
        return stepRepository.findByJobExecutionId(template, job.tablePrefix(), jobExecutionId)
                .stream()
                .map(this::toStepExecutionDto)
                .toList();
    }

    private void validatePeriod(TrackedJob job, LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new InvalidDateRangeException("endDate não pode ser anterior a startDate");
        }
        long days = endDate.toEpochDay() - startDate.toEpochDay();
        if (days > job.maxPeriodDays()) {
            throw new InvalidDateRangeException(
                    "Período máximo permitido para o job '" + job.key() + "' é de " + job.maxPeriodDays() + " dias");
        }
    }

    private JobExecutionDto toJobExecutionDto(JobExecutionRow row, TrackedJob job) {
        return new JobExecutionDto(
                row.jobExecutionId,
                row.jobInstanceId,
                row.jobName,
                job.displayName(),
                row.status,
                statusMapper.normalize(row.status).name(),
                row.exitCode,
                statusMapper.truncateExitMessage(row.exitMessage),
                row.createTime,
                row.startTime,
                row.endTime,
                statusMapper.calculateDurationSeconds(row.startTime, row.endTime),
                row.lastUpdated,
                statusMapper.isPossibleStuck(row.status, row.startTime, row.endTime, job.stuckThresholdMinutes())
        );
    }

    private ExecutionDetailDto toExecutionDetailDto(JobExecutionRow row, TrackedJob job, List<StepExecutionDto> steps) {
        return new ExecutionDetailDto(
                row.jobExecutionId,
                row.jobInstanceId,
                row.jobName,
                job.displayName(),
                row.status,
                statusMapper.normalize(row.status).name(),
                row.exitCode,
                statusMapper.truncateExitMessage(row.exitMessage),
                row.createTime,
                row.startTime,
                row.endTime,
                statusMapper.calculateDurationSeconds(row.startTime, row.endTime),
                row.lastUpdated,
                statusMapper.isPossibleStuck(row.status, row.startTime, row.endTime, job.stuckThresholdMinutes()),
                steps
        );
    }

    private StepExecutionDto toStepExecutionDto(StepExecutionRow row) {
        return new StepExecutionDto(
                row.stepExecutionId,
                row.stepName,
                row.status,
                statusMapper.normalize(row.status).name(),
                row.exitCode,
                statusMapper.truncateExitMessage(row.exitMessage),
                row.readCount,
                row.writeCount,
                row.commitCount,
                row.rollbackCount,
                row.readSkipCount,
                row.processSkipCount,
                row.writeSkipCount,
                row.filterCount,
                row.startTime,
                row.endTime,
                statusMapper.calculateDurationSeconds(row.startTime, row.endTime)
        );
    }
}
