package com.example.tracking.api;

import io.restassured.RestAssured;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

class JobApiTest extends BaseApiTest {

    @Test
    void listJobs_returns200WithActiveJobs() {
        asAdmin()
            .when()
                .get("/api/tracking/jobs")
            .then()
                .statusCode(200)
                .body("$", hasSize(greaterThanOrEqualTo(1)))
                .body("[0].key", notNullValue())
                .body("[0].displayName", notNullValue())
                .body("[0].enabled", equalTo(true));
    }

    @Test
    void listJobs_returns401WhenUnauthenticated() {
        given()
            .when()
                .get("/api/tracking/jobs")
            .then()
                .statusCode(401);
    }

    @Test
    void listJobs_returnsJobsSortedByDisplayName() {
        var response = asAdmin()
            .when()
                .get("/api/tracking/jobs")
            .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("displayName", String.class);

        for (int i = 0; i < response.size() - 1; i++) {
            org.assertj.core.api.Assertions
                .assertThat(response.get(i))
                .isLessThanOrEqualTo(response.get(i + 1));
        }
    }
}
