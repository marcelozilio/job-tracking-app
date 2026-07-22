package com.example.tracking.service;

import com.example.tracking.datasource.DataSourceRegistry;
import com.example.tracking.dto.response.JobSummaryDto;
import com.example.tracking.exception.DatasourceUnavailableException;
import com.example.tracking.model.NormalizedStatus;
import com.example.tracking.model.TrackedJob;
import com.example.tracking.repository.JobExecutionRepository;
import com.example.tracking.repository.JobExecutionRepository.JobExecutionRow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class SummaryService {

    private static final Logger log = LoggerFactory.getLogger(SummaryService.class);

    private final JobService jobService;
    private final DataSourceRegistry registry;
    private final JobExecutionRepository executionRepository;
    private final StatusMapper statusMapper;

    public SummaryService(JobService jobService,
                          DataSourceRegistry registry,
                          JobExecutionRepository executionRepository,
                          StatusMapper statusMapper) {
        this.jobService = jobService;
        this.registry = registry;
        this.executionRepository = executionRepository;
        this.statusMapper = statusMapper;
    }

    public List<JobSummaryDto> getSummary(LocalDate date, List<String> jobKeys) {
        List<TrackedJob> jobs = resolveJobs(jobKeys);
        LocalDateTime startDt = date.atStartOfDay();
        LocalDateTime endDt   = date.plusDays(1).atStartOfDay();

        return jobs.stream()
                .map(job -> buildSummary(job, startDt, endDt))
                .toList();
    }

    private List<TrackedJob> resolveJobs(List<String> jobKeys) {
        if (jobKeys == null || jobKeys.isEmpty()) {
            return jobService.listActiveJobs().stream()
                    .map(dto -> jobService.findByKey(dto.key()))
                    .toList();
        }
        return jobKeys.stream()
                .map(jobService::findByKey)
                .toList();
    }

    private JobSummaryDto buildSummary(TrackedJob job, LocalDateTime startDt, LocalDateTime endDt) {
        try {
            NamedParameterJdbcTemplate template = registry.get(job.datasourceKey());

            Optional<JobExecutionRow> lastOpt = executionRepository
                    .findLastByJobNameAndDate(template, job.tablePrefix(), job.jobName(), startDt, endDt);

            int count = executionRepository
                    .countByJobNameAndDate(template, job.tablePrefix(), job.jobName(), startDt, endDt);

            if (lastOpt.isEmpty()) {
                return noExecutionSummary(job, count);
            }

            JobExecutionRow last = lastOpt.get();
            return new JobSummaryDto(
                    job.key(),
                    job.displayName(),
                    last.jobExecutionId,
                    last.status,
                    statusMapper.normalize(last.status).name(),
                    last.startTime,
                    last.endTime,
                    statusMapper.calculateDurationSeconds(last.startTime, last.endTime),
                    statusMapper.isPossibleStuck(last.status, last.startTime, last.endTime, job.stuckThresholdMinutes()),
                    true,
                    count
            );
        } catch (DatasourceUnavailableException e) {
            log.warn("Datasource indisponível para job '{}': {}", job.key(), e.getMessage());
            return noExecutionSummary(job, 0, false);
        }
    }

    private JobSummaryDto noExecutionSummary(TrackedJob job, int count) {
        return noExecutionSummary(job, count, true);
    }

    private JobSummaryDto noExecutionSummary(TrackedJob job, int count, boolean datasourceAvailable) {
        return new JobSummaryDto(
                job.key(),
                job.displayName(),
                null,
                null,
                NormalizedStatus.NO_EXECUTION.name(),
                null,
                null,
                null,
                false,
                datasourceAvailable,
                count
        );
    }
}
