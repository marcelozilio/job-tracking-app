package com.example.tracking.repository;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Repository
public class StepExecutionRepository {

    public List<StepExecutionRow> findByJobExecutionId(NamedParameterJdbcTemplate template,
                                                        String tablePrefix,
                                                        Long jobExecutionId) {
        String sql = """
                SELECT STEP_EXECUTION_ID, JOB_EXECUTION_ID, STEP_NAME,
                       STATUS, EXIT_CODE, EXIT_MESSAGE,
                       READ_COUNT, WRITE_COUNT, COMMIT_COUNT, ROLLBACK_COUNT,
                       READ_SKIP_COUNT, PROCESS_SKIP_COUNT, WRITE_SKIP_COUNT, FILTER_COUNT,
                       START_TIME, END_TIME, LAST_UPDATED
                FROM %sSTEP_EXECUTION
                WHERE JOB_EXECUTION_ID = :jobExecutionId
                ORDER BY START_TIME ASC, STEP_EXECUTION_ID ASC
                """.formatted(tablePrefix);

        return template.query(sql, Map.of("jobExecutionId", jobExecutionId), (rs, rowNum) -> {
            StepExecutionRow row = new StepExecutionRow();
            row.stepExecutionId    = rs.getLong("STEP_EXECUTION_ID");
            row.jobExecutionId     = rs.getLong("JOB_EXECUTION_ID");
            row.stepName           = rs.getString("STEP_NAME");
            row.status             = rs.getString("STATUS");
            row.exitCode           = rs.getString("EXIT_CODE");
            row.exitMessage        = rs.getString("EXIT_MESSAGE");
            row.readCount          = rs.getLong("READ_COUNT");
            row.writeCount         = rs.getLong("WRITE_COUNT");
            row.commitCount        = rs.getLong("COMMIT_COUNT");
            row.rollbackCount      = rs.getLong("ROLLBACK_COUNT");
            row.readSkipCount      = rs.getLong("READ_SKIP_COUNT");
            row.processSkipCount   = rs.getLong("PROCESS_SKIP_COUNT");
            row.writeSkipCount     = rs.getLong("WRITE_SKIP_COUNT");
            row.filterCount        = rs.getLong("FILTER_COUNT");
            row.startTime          = rs.getObject("START_TIME",   LocalDateTime.class);
            row.endTime            = rs.getObject("END_TIME",     LocalDateTime.class);
            row.lastUpdated        = rs.getObject("LAST_UPDATED", LocalDateTime.class);
            return row;
        });
    }

    public static class StepExecutionRow {
        public Long stepExecutionId;
        public Long jobExecutionId;
        public String stepName;
        public String status;
        public String exitCode;
        public String exitMessage;
        public long readCount;
        public long writeCount;
        public long commitCount;
        public long rollbackCount;
        public long readSkipCount;
        public long processSkipCount;
        public long writeSkipCount;
        public long filterCount;
        public LocalDateTime startTime;
        public LocalDateTime endTime;
        public LocalDateTime lastUpdated;
    }
}
