package com.example.tracking.api;

import com.example.tracking.api.fixture.BatchDataFixture;
import com.example.tracking.datasource.DataSourceRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

import static io.restassured.RestAssured.given;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;

class ExecutionApiTest extends BaseApiTest {

    @Autowired
    private BatchDataFixture fixture;

    @Autowired
    private DataSourceRegistry registry;

    private final LocalDate today = LocalDate.now();
    private final LocalDateTime todayMorning = today.atTime(8, 0);

    @BeforeEach
    void resetData() {
        fixture.reset(registry.get("customer"));
        fixture.reset(registry.get("invoice"));
    }

    @Test
    void listExecutions_returns200WithResults() {
        long execId = fixture.insertCompletedExecution(registry.get("customer"), "importCustomersJob", todayMorning);
        fixture.insertStep(registry.get("customer"), execId, "readStep", "COMPLETED", 100, 100);

        asAdmin()
            .param("startDate", today.toString())
            .param("endDate", today.toString())
            .when()
                .get("/api/tracking/jobs/import-customers/executions")
            .then()
                .statusCode(200)
                .body("totalElements", equalTo(1))
                .body("content", hasSize(1))
                .body("content[0].normalizedStatus", equalTo("SUCCESS"))
                .body("content[0].durationSeconds", greaterThan(0));
    }

    @Test
    void listExecutions_returnsPaginatedResults() {
        for (int i = 0; i < 25; i++) {
            fixture.insertCompletedExecution(registry.get("customer"), "importCustomersJob",
                    todayMorning.plusMinutes(i));
        }

        asAdmin()
            .param("startDate", today.toString())
            .param("endDate", today.toString())
            .param("page", 0)
            .param("size", 10)
            .when()
                .get("/api/tracking/jobs/import-customers/executions")
            .then()
                .statusCode(200)
                .body("totalElements", equalTo(25))
                .body("content", hasSize(10))
                .body("page", equalTo(0))
                .body("size", equalTo(10));
    }

    @Test
    void listExecutions_returns400WhenPeriodExceedsMax() {
        asAdmin()
            .param("startDate", today.minusDays(40).toString())
            .param("endDate", today.toString())
            .when()
                .get("/api/tracking/jobs/import-customers/executions")
            .then()
                .statusCode(400)
                .body("message", containsString("31"));
    }

    @Test
    void listExecutions_returns400WhenEndBeforeStart() {
        asAdmin()
            .param("startDate", today.toString())
            .param("endDate", today.minusDays(1).toString())
            .when()
                .get("/api/tracking/jobs/import-customers/executions")
            .then()
                .statusCode(400)
                .body("message", containsString("endDate"));
    }

    @Test
    void listExecutions_returns400WhenMissingParams() {
        asAdmin()
            .param("startDate", today.toString())
            .when()
                .get("/api/tracking/jobs/import-customers/executions")
            .then()
                .statusCode(400);
    }

    @Test
    void listExecutions_returns404ForUnknownJob() {
        asAdmin()
            .param("startDate", today.toString())
            .param("endDate", today.toString())
            .when()
                .get("/api/tracking/jobs/nonexistent-job/executions")
            .then()
                .statusCode(404)
                .body("message", containsString("nonexistent-job"));
    }

    @Test
    void listExecutions_returns401WhenUnauthenticated() {
        given()
            .param("startDate", today.toString())
            .param("endDate", today.toString())
            .when()
                .get("/api/tracking/jobs/import-customers/executions")
            .then()
                .statusCode(401);
    }

    @Test
    void listExecutions_returnsEmptyPageWhenNoData() {
        asAdmin()
            .param("startDate", today.toString())
            .param("endDate", today.toString())
            .when()
                .get("/api/tracking/jobs/import-customers/executions")
            .then()
                .statusCode(200)
                .body("totalElements", equalTo(0))
                .body("content", hasSize(0));
    }

    @Test
    void getDetail_returns200WithSteps() {
        long execId = fixture.insertCompletedExecution(registry.get("customer"), "importCustomersJob", todayMorning);
        fixture.insertStep(registry.get("customer"), execId, "readStep",    "COMPLETED", 500, 500);
        fixture.insertStep(registry.get("customer"), execId, "processStep", "COMPLETED", 500, 490);

        asAdmin()
            .when()
                .get("/api/tracking/jobs/import-customers/executions/{id}", execId)
            .then()
                .statusCode(200)
                .body("jobExecutionId", equalTo((int) execId))
                .body("normalizedStatus", equalTo("SUCCESS"))
                .body("steps", hasSize(2))
                .body("steps[0].stepName", equalTo("readStep"))
                .body("steps[0].readCount", equalTo(500));
    }

    @Test
    void getDetail_returns404WhenNotFound() {
        asAdmin()
            .when()
                .get("/api/tracking/jobs/import-customers/executions/99999")
            .then()
                .statusCode(404);
    }

    @Test
    void getDetail_returns404WhenExecutionBelongsToOtherJob() {
        long execId = fixture.insertCompletedExecution(registry.get("customer"), "importCustomersJob", todayMorning);

        asAdmin()
            .when()
                .get("/api/tracking/jobs/process-invoices/executions/{id}", execId)
            .then()
                .statusCode(404);
    }

    @Test
    void listSteps_returns200() {
        long execId = fixture.insertCompletedExecution(registry.get("customer"), "importCustomersJob", todayMorning);
        fixture.insertStep(registry.get("customer"), execId, "mainStep", "COMPLETED", 1000, 980);

        asAdmin()
            .when()
                .get("/api/tracking/jobs/import-customers/executions/{id}/steps", execId)
            .then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].stepName", equalTo("mainStep"))
                .body("[0].readCount", equalTo(1000))
                .body("[0].writeCount", equalTo(980));
    }
}
