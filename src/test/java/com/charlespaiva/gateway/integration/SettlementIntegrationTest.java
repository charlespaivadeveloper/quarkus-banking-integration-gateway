package com.charlespaiva.gateway.integration;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

@Tag("integration")
@QuarkusTest
@QuarkusTestResource(OracleAndWireMockTestResource.class)
class SettlementIntegrationTest {

    private static final String API_KEY = "dev-banking-gateway-key-2026";

    @Test
    void shouldProcessSettlementTranslateToXmlPersistInOracleAndHonorIdempotency() {
        String requestPayload = """
                {
                  "externalReference": "CORE-TX-2026-0001",
                  "debtor": { "ispb": "00000000", "branch": "0001", "accountNumber": "1234567" },
                  "creditor": { "ispb": "60701190", "branch": "0432", "accountNumber": "9876543" },
                  "amount": 1500.00,
                  "currency": "BRL",
                  "settlementDate": "2026-12-07"
                }
                """;

        String createdId = given()
                .contentType(ContentType.JSON)
                .header("X-API-Key", API_KEY)
                .header("Idempotency-Key", "idem-test-0001")
                .header("X-Correlation-Id", "corr-test-0001")
                .body(requestPayload)
                .when()
                .post("/api/v1/settlements")
                .then()
                .statusCode(201)
                .header("X-Correlation-Id", equalTo("corr-test-0001"))
                .body("status", equalTo("SETTLED"))
                .body("clearingProtocol", equalTo("CLR-TEST-001"))
                .body("idempotentReplay", equalTo(false))
                .body("generatedIso20022Xml", containsString("<EndToEndId>CORE-TX-2026-0001</EndToEndId>"))
                .extract()
                .path("id");

        given()
                .contentType(ContentType.JSON)
                .header("X-API-Key", API_KEY)
                .header("Idempotency-Key", "idem-test-0001")
                .body(requestPayload)
                .when()
                .post("/api/v1/settlements")
                .then()
                .statusCode(200)
                .body("id", equalTo(createdId))
                .body("idempotentReplay", equalTo(true));

        given()
                .header("X-API-Key", API_KEY)
                .queryParam("date", "2026-12-07")
                .when()
                .get("/api/v1/reconciliation/divergences")
                .then()
                .statusCode(200)
                .body("size()", equalTo(1))
                .body("[0].externalReference", equalTo("CORE-TX-2026-0002"))
                .body("[0].divergenceType", equalTo("NOT_RECEIVED_FROM_CORE"));
    }

    @Test
    void shouldRejectUnauthorizedRequestWithRfc7807() {
        given()
                .contentType(ContentType.JSON)
                .when()
                .get("/api/v1/reconciliation/divergences")
                .then()
                .statusCode(401)
                .body("status", equalTo(401))
                .body("title", notNullValue());
    }
}
