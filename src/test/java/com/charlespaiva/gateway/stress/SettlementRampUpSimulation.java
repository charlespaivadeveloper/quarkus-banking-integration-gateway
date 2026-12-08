package com.charlespaiva.gateway.stress;

import io.gatling.javaapi.core.ScenarioBuilder;

import java.util.UUID;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

public class SettlementRampUpSimulation extends BaseSimulation {

    private final ScenarioBuilder scenario = scenario("Settlement Ramp-Up Load")
        .exec(session -> session
            .set("idempotencyKey", UUID.randomUUID().toString())
            .set("externalRef", "RAMP-" + UUID.randomUUID().toString().substring(0, 8)))
        .exec(
            http("POST /api/v1/settlements")
                .post("/api/v1/settlements")
                .header("Idempotency-Key", "#{idempotencyKey}")
                .body(StringBody(SETTLEMENT_BODY))
                .check(status().in(201, 200))
        );

    {
        setUp(
            scenario.injectOpen(
                nothingFor(5),
                rampUsersPerSec(1).to(50).during(60),
                constantUsersPerSec(50).during(120),
                rampUsersPerSec(50).to(0).during(30)
            )
        )
        .protocols(httpProtocol)
        .assertions(
            global().responseTime().percentile(95).lt(2000),
            global().failedRequests().percent().lt(1.0)
        );
    }
}
