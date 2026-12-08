package com.charlespaiva.gateway.stress;

import io.gatling.javaapi.core.ChainBuilder;
import io.gatling.javaapi.core.ScenarioBuilder;

import java.util.UUID;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

public class SoakTestSimulation extends BaseSimulation {

    private static final int SOAK_DURATION_SECONDS =
        Integer.parseInt(System.getProperty("stress.soakDuration", "600"));

    private final ChainBuilder createAndQuery = exec(
        session -> session
            .set("idempotencyKey", UUID.randomUUID().toString())
            .set("externalRef", "SOAK-" + UUID.randomUUID().toString().substring(0, 8))
    )
    .exec(
        http("POST /api/v1/settlements")
            .post("/api/v1/settlements")
            .header("Idempotency-Key", "#{idempotencyKey}")
            .body(StringBody(SETTLEMENT_BODY))
            .check(status().in(201, 200))
            .check(jsonPath("$.id").saveAs("settlementId"))
    )
    .pause(1, 2)
    .exec(
        http("GET /api/v1/settlements/{id}")
            .get("/api/v1/settlements/#{settlementId}")
            .check(status().is(200))
    )
    .pause(1, 3);

    private final ChainBuilder reconciliationCheck = exec(
        http("GET /api/v1/reconciliation/divergences")
            .get("/api/v1/reconciliation/divergences")
            .queryParam("limit", "50")
            .check(status().is(200))
    )
    .pause(2, 5);

    private final ScenarioBuilder scenario = scenario("Settlement Soak Test")
        .forever().on(
            randomSwitch()
                .on(
                    percent(80.0).then(createAndQuery),
                    percent(20.0).then(reconciliationCheck)
                )
        );

    {
        setUp(
            scenario.injectClosed(
                rampConcurrentUsers(0).to(20).during(60),
                constantConcurrentUsers(20).during(SOAK_DURATION_SECONDS)
            )
        )
        .protocols(httpProtocol)
        .assertions(
            global().responseTime().percentile(95).lt(1000),
            global().failedRequests().percent().lt(0.5)
        );
    }
}
