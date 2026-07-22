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

class SummaryApiTest extends BaseApiTest {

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
    void getSummary_returnsAllJobsForDate() {
        asAdmin()
            .param("date", today.toString())
            .when()
                .get("/api/tracking/summary")
            .then()
                .statusCode(200)
                .body("$", hasSize(2))
                .body("jobKey", hasItems("import-customers", "process-invoices"));
    }

    @Test
    void getSummary_returnsNoExecutionWhenEmpty() {
        asAdmin()
            .param("date", today.toString())
            .when()
                .get("/api/tracking/summary")
            .then()
                .statusCode(200)
                .body("[0].normalizedStatus", equalTo("NO_EXECUTION"))
                .body("[0].lastExecutionId", nullValue())
                .body("[0].executionCount", equalTo(0))
                .body("[0].datasourceAvailable", equalTo(true));
    }

    @Test
    void getSummary_returnsSuccessWhenExecutionCompleted() {
        fixture.insertCompletedExecution(registry.get("customer"), "importCustomersJob", todayMorning);

        asAdmin()
            .param("date", today.toString())
            .param("jobs", "import-customers")
            .when()
                .get("/api/tracking/summary")
            .then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].normalizedStatus", equalTo("SUCCESS"))
                .body("[0].executionCount", equalTo(1))
                .body("[0].lastExecutionId", notNullValue())
                .body("[0].datasourceAvailable", equalTo(true));
    }

    @Test
    void getSummary_countsMultipleExecutionsForDay() {
        fixture.insertCompletedExecution(registry.get("customer"), "importCustomersJob", todayMorning);
        fixture.insertCompletedExecution(registry.get("customer"), "importCustomersJob", todayMorning.plusHours(2));
        fixture.insertCompletedExecution(registry.get("customer"), "importCustomersJob", todayMorning.plusHours(4));

        asAdmin()
            .param("date", today.toString())
            .param("jobs", "import-customers")
            .when()
                .get("/api/tracking/summary")
            .then()
                .statusCode(200)
                .body("[0].executionCount", equalTo(3));
    }

    @Test
    void getSummary_returnsOnlyRequestedJobs() {
        asAdmin()
            .param("date", today.toString())
            .param("jobs", "import-customers")
            .when()
                .get("/api/tracking/summary")
            .then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].jobKey", equalTo("import-customers"));
    }

    @Test
    void getSummary_returns400WhenDateMissing() {
        asAdmin()
            .when()
                .get("/api/tracking/summary")
            .then()
                .statusCode(400);
    }

    @Test
    void getSummary_returns401WhenUnauthenticated() {
        given()
            .param("date", today.toString())
            .when()
                .get("/api/tracking/summary")
            .then()
                .statusCode(401);
    }

    @Test
    void getSummary_returns404ForUnknownJobKey() {
        asAdmin()
            .param("date", today.toString())
            .param("jobs", "nonexistent")
            .when()
                .get("/api/tracking/summary")
            .then()
                .statusCode(404);
    }
}
