package com.example.tracking.api.fixture;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class BatchDataFixture {

    private final AtomicLong seq = new AtomicLong(1);

    public long insertCompletedExecution(NamedParameterJdbcTemplate template,
                                          String jobName,
                                          LocalDateTime createTime) {
        long instanceId = seq.getAndIncrement();
        long execId     = seq.getAndIncrement();

        template.update("""
                INSERT INTO BATCH_JOB_INSTANCE (JOB_INSTANCE_ID, VERSION, JOB_NAME, JOB_KEY)
                VALUES (:id, 0, :jobName, :key)
                """, Map.of("id", instanceId, "jobName", jobName, "key", "key-" + instanceId));

        template.update("""
                INSERT INTO BATCH_JOB_EXECUTION
                    (JOB_EXECUTION_ID, VERSION, JOB_INSTANCE_ID, CREATE_TIME, START_TIME, END_TIME,
                     STATUS, EXIT_CODE, EXIT_MESSAGE, LAST_UPDATED)
                VALUES (:id, 2, :instanceId, :createTime, :startTime, :endTime,
                        'COMPLETED', 'COMPLETED', '', :lastUpdated)
                """, Map.of(
                "id", execId,
                "instanceId", instanceId,
                "createTime", createTime,
                "startTime",  createTime,
                "endTime",    createTime.plusMinutes(30),
                "lastUpdated", createTime.plusMinutes(30)
        ));

        template.update("""
                INSERT INTO BATCH_JOB_EXECUTION_CONTEXT (JOB_EXECUTION_ID, SHORT_CONTEXT)
                VALUES (:id, '{}')
                """, Map.of("id", execId));

        return execId;
    }

    public long insertFailedExecution(NamedParameterJdbcTemplate template,
                                       String jobName,
                                       LocalDateTime createTime,
                                       String errorMessage) {
        long instanceId = seq.getAndIncrement();
        long execId     = seq.getAndIncrement();

        template.update("""
                INSERT INTO BATCH_JOB_INSTANCE (JOB_INSTANCE_ID, VERSION, JOB_NAME, JOB_KEY)
                VALUES (:id, 0, :jobName, :key)
                """, Map.of("id", instanceId, "jobName", jobName, "key", "key-" + instanceId));

        template.update("""
                INSERT INTO BATCH_JOB_EXECUTION
                    (JOB_EXECUTION_ID, VERSION, JOB_INSTANCE_ID, CREATE_TIME, START_TIME, END_TIME,
                     STATUS, EXIT_CODE, EXIT_MESSAGE, LAST_UPDATED)
                VALUES (:id, 2, :instanceId, :createTime, :startTime, :endTime,
                        'FAILED', 'FAILED', :error, :lastUpdated)
                """, Map.of(
                "id", execId,
                "instanceId", instanceId,
                "createTime", createTime,
                "startTime",  createTime,
                "endTime",    createTime.plusMinutes(5),
                "lastUpdated", createTime.plusMinutes(5),
                "error", errorMessage
        ));

        template.update("""
                INSERT INTO BATCH_JOB_EXECUTION_CONTEXT (JOB_EXECUTION_ID, SHORT_CONTEXT)
                VALUES (:id, '{}')
                """, Map.of("id", execId));

        return execId;
    }

    public void insertStep(NamedParameterJdbcTemplate template,
                            long jobExecutionId,
                            String stepName,
                            String status,
                            long readCount,
                            long writeCount) {
        long stepId = seq.getAndIncrement();
        LocalDateTime now = LocalDateTime.now();

        template.update("""
                INSERT INTO BATCH_STEP_EXECUTION
                    (STEP_EXECUTION_ID, VERSION, STEP_NAME, JOB_EXECUTION_ID, CREATE_TIME,
                     START_TIME, END_TIME, STATUS, COMMIT_COUNT, READ_COUNT, FILTER_COUNT,
                     WRITE_COUNT, READ_SKIP_COUNT, WRITE_SKIP_COUNT, PROCESS_SKIP_COUNT,
                     ROLLBACK_COUNT, EXIT_CODE, EXIT_MESSAGE, LAST_UPDATED)
                VALUES (:id, 1, :stepName, :execId, :now,
                        :now, :endTime, :status, 1, :readCount, 0,
                        :writeCount, 0, 0, 0,
                        0, :status, '', :now)
                """, Map.of(
                "id", stepId,
                "stepName", stepName,
                "execId", jobExecutionId,
                "now", now,
                "endTime", now.plusMinutes(5),
                "status", status,
                "readCount", readCount,
                "writeCount", writeCount
        ));

        template.update("""
                INSERT INTO BATCH_STEP_EXECUTION_CONTEXT (STEP_EXECUTION_ID, SHORT_CONTEXT)
                VALUES (:id, '{}')
                """, Map.of("id", stepId));
    }

    public void reset(NamedParameterJdbcTemplate template) {
        template.update("DELETE FROM BATCH_STEP_EXECUTION_CONTEXT", Map.of());
        template.update("DELETE FROM BATCH_STEP_EXECUTION", Map.of());
        template.update("DELETE FROM BATCH_JOB_EXECUTION_CONTEXT", Map.of());
        template.update("DELETE FROM BATCH_JOB_EXECUTION_PARAMS", Map.of());
        template.update("DELETE FROM BATCH_JOB_EXECUTION", Map.of());
        template.update("DELETE FROM BATCH_JOB_INSTANCE", Map.of());
        seq.set(1);
    }
}
