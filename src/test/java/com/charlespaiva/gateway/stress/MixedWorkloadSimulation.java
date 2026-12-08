package com.charlespaiva.gateway.stress;

import io.gatling.javaapi.core.ChainBuilder;
import io.gatling.javaapi.core.ScenarioBuilder;

import java.util.UUID;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

public class MixedWorkloadSimulation extends BaseSimulation {

    private final ChainBuilder createSettlement = exec(
        session -> session
            .set("idempotencyKey", UUID.randomUUID().toString())
            .set("externalRef", "MIX-POST-" + UUID.randomUUID().toString().substring(0, 8))
    )
    .exec(
        http("POST /api/v1/settlements")
            .post("/api/v1/settlements")
            .header("Idempotency-Key", "#{idempotencyKey}")
            .body(StringBody(SETTLEMENT_BODY))
            .check(status().in(201, 200))
    );

    private final ChainBuilder createAndQuerySettlement = exec(
        session -> session
            .set("idempotencyKey", UUID.randomUUID().toString())
            .set("externalRef", "MIX-GET-" + UUID.randomUUID().toString().substring(0, 8))
    )
    .exec(
        http("POST /api/v1/settlements (for query)")
            .post("/api/v1/settlements")
            .header("Idempotency-Key", "#{idempotencyKey}")
            .body(StringBody(SETTLEMENT_BODY))
            .check(status().in(201, 200))
            .check(jsonPath("$.id").saveAs("settlementId"))
    )
    .exec(
        http("GET /api/v1/settlements/{id}")
            .get("/api/v1/settlements/#{settlementId}")
            .check(status().is(200))
    );

    private final ChainBuilder queryReconciliation = exec(
        http("GET /api/v1/reconciliation/divergences")
            .get("/api/v1/reconciliation/divergences")
            .queryParam("limit", "50")
            .check(status().is(200))
    );

    private final ScenarioBuilder postScenario = scenario("POST Settlements (60%)")
        .exec(createSettlement);

    private final ScenarioBuilder getScenario = scenario("GET Settlements (30%)")
        .exec(createAndQuerySettlement);

    private final ScenarioBuilder reconciliationScenario = scenario("GET Reconciliation (10%)")
        .exec(queryReconciliation);

    {
        setUp(
            postScenario.injectOpen(
                rampUsersPerSec(1).to(30).during(60),
                constantUsersPerSec(30).during(120)
            ),
            getScenario.injectOpen(
                rampUsersPerSec(1).to(15).during(60),
                constantUsersPerSec(15).during(120)
            ),
            reconciliationScenario.injectOpen(
                rampUsersPerSec(1).to(5).during(60),
                constantUsersPerSec(5).during(120)
            )
        )
        .protocols(httpProtocol)
        .assertions(
            details("POST /api/v1/settlements").responseTime().percentile(95).lt(2000),
            details("GET /api/v1/settlements/{id}").responseTime().percentile(95).lt(500),
            details("GET /api/v1/reconciliation/divergences").responseTime().percentile(95).lt(1000),
            global().failedRequests().percent().lt(1.0)
        );
    }
}
