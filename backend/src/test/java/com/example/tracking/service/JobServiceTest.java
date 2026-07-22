package com.example.tracking.service;

import com.example.tracking.config.TrackedJobsProperties;
import com.example.tracking.config.TrackedJobsProperties.JobProperties;
import com.example.tracking.dto.response.JobDto;
import com.example.tracking.exception.JobNotFoundException;
import com.example.tracking.model.TrackedJob;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

class JobServiceTest {

    private JobService service;

    @BeforeEach
    void setUp() {
        TrackedJobsProperties properties = new TrackedJobsProperties();
        properties.setJobs(List.of(
                jobProps("job-b", "jobB", "Zebra Job", true),
                jobProps("job-a", "jobA", "Alpha Job", true),
                jobProps("job-c", "jobC", "Disabled Job", false)
        ));
        service = new JobService(properties);
    }

    @Test
    void listActiveJobs_returnsOnlyEnabledJobsSortedByDisplayName() {
        List<JobDto> jobs = service.listActiveJobs();

        assertThat(jobs).hasSize(2);
        assertThat(jobs.get(0).displayName()).isEqualTo("Alpha Job");
        assertThat(jobs.get(1).displayName()).isEqualTo("Zebra Job");
    }

    @Test
    void listActiveJobs_mapsFieldsCorrectly() {
        JobDto dto = service.listActiveJobs().get(0);

        assertThat(dto.key()).isEqualTo("job-a");
        assertThat(dto.jobName()).isEqualTo("jobA");
        assertThat(dto.enabled()).isTrue();
    }

    @Test
    void findByKey_returnsJobWhenEnabled() {
        TrackedJob job = service.findByKey("job-a");

        assertThat(job.key()).isEqualTo("job-a");
        assertThat(job.jobName()).isEqualTo("jobA");
        assertThat(job.displayName()).isEqualTo("Alpha Job");
    }

    @Test
    void findByKey_throwsWhenKeyUnknown() {
        assertThatThrownBy(() -> service.findByKey("unknown"))
                .isInstanceOf(JobNotFoundException.class)
                .hasMessageContaining("unknown");
    }

    @Test
    void findByKey_throwsWhenJobIsDisabled() {
        assertThatThrownBy(() -> service.findByKey("job-c"))
                .isInstanceOf(JobNotFoundException.class);
    }

    @Test
    void isEnabled_returnsTrueForEnabledJob() {
        assertThat(service.isEnabled("job-a")).isTrue();
    }

    @Test
    void isEnabled_returnsFalseForDisabledJob() {
        assertThat(service.isEnabled("job-c")).isFalse();
    }

    @Test
    void isEnabled_returnsFalseForUnknownKey() {
        assertThat(service.isEnabled("nonexistent")).isFalse();
    }

    private static JobProperties jobProps(String key, String jobName, String displayName, boolean enabled) {
        JobProperties p = new JobProperties();
        p.setKey(key);
        p.setJobName(jobName);
        p.setDisplayName(displayName);
        p.setDescription("desc");
        p.setDatasourceKey("ds-" + key);
        p.setEnabled(enabled);
        return p;
    }
}
