package com.example.tracking.api;

import io.restassured.RestAssured;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

import static io.restassured.RestAssured.given;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

/**
 * Base para testes funcionais de API.
 *
 * Requer os containers de teste rodando:
 *   docker compose -f docker-compose.test.yml up -d
 *
 * Portas padrão: customer=3317, invoice=3318
 * Sobrescreva via variáveis de ambiente:
 *   FUNC_CUSTOMER_DB_URL, FUNC_INVOICE_DB_URL
 */
@SpringBootTest(webEnvironment = RANDOM_PORT)
@TestPropertySource(properties = {
    "tracking.datasources.customer.url=${FUNC_CUSTOMER_DB_URL:jdbc:mysql://localhost:3317/customer_batch_test?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Sao_Paulo}",
    "tracking.datasources.customer.username=${FUNC_CUSTOMER_DB_USER:tracking_user}",
    "tracking.datasources.customer.password=${FUNC_CUSTOMER_DB_PASS:tracking_pass}",
    "tracking.datasources.customer.hikari.connection-timeout=10000",
    "tracking.datasources.invoice.url=${FUNC_INVOICE_DB_URL:jdbc:mysql://localhost:3318/invoice_batch_test?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Sao_Paulo}",
    "tracking.datasources.invoice.username=${FUNC_INVOICE_DB_USER:tracking_user}",
    "tracking.datasources.invoice.password=${FUNC_INVOICE_DB_PASS:tracking_pass}",
    "tracking.datasources.invoice.hikari.connection-timeout=10000"
})
public abstract class BaseApiTest {

    @LocalServerPort
    int port;

    @BeforeEach
    void setUpRestAssured() {
        RestAssured.port = port;
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    protected RequestSpecification asAdmin() {
        return given().auth().basic("admin", "admin").contentType("application/json");
    }
}
