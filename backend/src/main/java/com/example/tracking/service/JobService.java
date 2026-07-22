package com.example.tracking.service;

import com.example.tracking.config.TrackedJobsProperties;
import com.example.tracking.dto.response.JobDto;
import com.example.tracking.exception.JobNotFoundException;
import com.example.tracking.model.TrackedJob;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class JobService {

    private final Map<String, TrackedJob> jobsByKey;

    public JobService(TrackedJobsProperties properties) {
        this.jobsByKey = properties.getJobs().stream()
                .map(this::toTrackedJob)
                .collect(Collectors.toUnmodifiableMap(TrackedJob::key, Function.identity()));
    }

    public List<JobDto> listActiveJobs() {
        return jobsByKey.values().stream()
                .filter(TrackedJob::enabled)
                .sorted(Comparator.comparing(TrackedJob::displayName))
                .map(job -> new JobDto(
                        job.key(),
                        job.jobName(),
                        job.displayName(),
                        job.description(),
                        job.enabled()))
                .toList();
    }

    public TrackedJob findByKey(String key) {
        TrackedJob job = jobsByKey.get(key);
        if (job == null || !job.enabled()) {
            throw new JobNotFoundException("Job não encontrado: " + key);
        }
        return job;
    }

    public boolean isEnabled(String key) {
        TrackedJob job = jobsByKey.get(key);
        return job != null && job.enabled();
    }

    private TrackedJob toTrackedJob(TrackedJobsProperties.JobProperties props) {
        return new TrackedJob(
                props.getKey(),
                props.getJobName(),
                props.getDisplayName(),
                props.getDescription(),
                props.getDatasourceKey(),
                props.getTablePrefix(),
                props.getStuckThresholdMinutes(),
                props.getMaxPeriodDays(),
                props.isEnabled()
        );
    }
}
