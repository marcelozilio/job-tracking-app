package com.example.tracking.api;

import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

class HealthApiTest extends BaseApiTest {

    @Test
    void actuatorHealth_returns200WithoutAuth() {
        given()
            .when()
                .get("/actuator/health")
            .then()
                .statusCode(200);
    }

    @Test
    void datasourceHealth_returns200WithBothDatasources() {
        asAdmin()
            .when()
                .get("/api/tracking/health/datasources")
            .then()
                .statusCode(200)
                .body("$", hasSize(2))
                .body("datasourceKey", hasItems("customer", "invoice"))
                .body("status", everyItem(equalTo("UP")));
    }

    @Test
    void datasourceHealth_returns401WhenUnauthenticated() {
        given()
            .when()
                .get("/api/tracking/health/datasources")
            .then()
                .statusCode(401);
    }

    @Test
    void response_containsSecurityHeaders() {
        asAdmin()
            .when()
                .get("/api/tracking/jobs")
            .then()
                .statusCode(200)
                .header("X-Content-Type-Options", equalTo("nosniff"))
                .header("X-Frame-Options", equalTo("DENY"));
    }

    @Test
    void response_containsRequestId() {
        asAdmin()
            .when()
                .get("/api/tracking/jobs")
            .then()
                .statusCode(200)
                .header("X-Request-Id", notNullValue());
    }
}
