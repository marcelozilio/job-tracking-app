package com.example.tracking.repository;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JobExecutionRepository {

    private RowMapper<JobExecutionRow> rowMapper() {
        return (rs, rowNum) -> {
            JobExecutionRow row = new JobExecutionRow();
            row.jobExecutionId = rs.getLong("JOB_EXECUTION_ID");
            row.jobInstanceId  = rs.getLong("JOB_INSTANCE_ID");
            row.jobName        = rs.getString("JOB_NAME");
            row.status         = rs.getString("STATUS");
            row.exitCode       = rs.getString("EXIT_CODE");
            row.exitMessage    = rs.getString("EXIT_MESSAGE");
            row.createTime     = rs.getObject("CREATE_TIME",  LocalDateTime.class);
            row.startTime      = rs.getObject("START_TIME",   LocalDateTime.class);
            row.endTime        = rs.getObject("END_TIME",     LocalDateTime.class);
            row.lastUpdated    = rs.getObject("LAST_UPDATED", LocalDateTime.class);
            return row;
        };
    }

    private String selectSql(String tablePrefix) {
        return """
                SELECT je.JOB_EXECUTION_ID, je.JOB_INSTANCE_ID, ji.JOB_NAME,
                       je.STATUS, je.EXIT_CODE, je.EXIT_MESSAGE,
                       je.CREATE_TIME, je.START_TIME, je.END_TIME, je.LAST_UPDATED
                FROM %sJOB_EXECUTION je
                JOIN %sJOB_INSTANCE ji ON je.JOB_INSTANCE_ID = ji.JOB_INSTANCE_ID
                """.formatted(tablePrefix, tablePrefix);
    }

    public List<JobExecutionRow> findByJobNameAndPeriod(NamedParameterJdbcTemplate template,
                                                         String tablePrefix,
                                                         String jobName,
                                                         LocalDateTime startDateTime,
                                                         LocalDateTime endDateTime,
                                                         int offset,
                                                         int limit) {
        String sql = selectSql(tablePrefix) + """
                WHERE ji.JOB_NAME = :jobName
                  AND je.CREATE_TIME >= :startDateTime
                  AND je.CREATE_TIME < :endDateTime
                ORDER BY je.CREATE_TIME DESC
                LIMIT :limit OFFSET :offset
                """;

        return template.query(sql, Map.of(
                "jobName", jobName,
                "startDateTime", startDateTime,
                "endDateTime", endDateTime,
                "limit", limit,
                "offset", offset
        ), rowMapper());
    }

    public int countByJobNameAndPeriod(NamedParameterJdbcTemplate template,
                                       String tablePrefix,
                                       String jobName,
                                       LocalDateTime startDateTime,
                                       LocalDateTime endDateTime) {
        String sql = """
                SELECT COUNT(*)
                FROM %sJOB_EXECUTION je
                JOIN %sJOB_INSTANCE ji ON je.JOB_INSTANCE_ID = ji.JOB_INSTANCE_ID
                WHERE ji.JOB_NAME = :jobName
                  AND je.CREATE_TIME >= :startDateTime
                  AND je.CREATE_TIME < :endDateTime
                """.formatted(tablePrefix, tablePrefix);

        Integer count = template.queryForObject(sql, Map.of(
                "jobName", jobName,
                "startDateTime", startDateTime,
                "endDateTime", endDateTime
        ), Integer.class);
        return count != null ? count : 0;
    }

    public Optional<JobExecutionRow> findByIdAndJobName(NamedParameterJdbcTemplate template,
                                                         String tablePrefix,
                                                         Long jobExecutionId,
                                                         String jobName) {
        String sql = selectSql(tablePrefix) + """
                WHERE je.JOB_EXECUTION_ID = :jobExecutionId
                  AND ji.JOB_NAME = :jobName
                """;

        return template.query(sql, Map.of(
                "jobExecutionId", jobExecutionId,
                "jobName", jobName
        ), rowMapper()).stream().findFirst();
    }

    public Optional<JobExecutionRow> findLastByJobNameAndDate(NamedParameterJdbcTemplate template,
                                                               String tablePrefix,
                                                               String jobName,
                                                               LocalDateTime startDateTime,
                                                               LocalDateTime endDateTime) {
        String sql = selectSql(tablePrefix) + """
                WHERE ji.JOB_NAME = :jobName
                  AND je.CREATE_TIME >= :startDateTime
                  AND je.CREATE_TIME < :endDateTime
                ORDER BY je.CREATE_TIME DESC
                LIMIT 1
                """;

        return template.query(sql, Map.of(
                "jobName", jobName,
                "startDateTime", startDateTime,
                "endDateTime", endDateTime
        ), rowMapper()).stream().findFirst();
    }

    public int countByJobNameAndDate(NamedParameterJdbcTemplate template,
                                     String tablePrefix,
                                     String jobName,
                                     LocalDateTime startDateTime,
                                     LocalDateTime endDateTime) {
        return countByJobNameAndPeriod(template, tablePrefix, jobName, startDateTime, endDateTime);
    }

    public static class JobExecutionRow {
        public Long jobExecutionId;
        public Long jobInstanceId;
        public String jobName;
        public String status;
        public String exitCode;
        public String exitMessage;
        public LocalDateTime createTime;
        public LocalDateTime startTime;
        public LocalDateTime endTime;
        public LocalDateTime lastUpdated;
    }
}
