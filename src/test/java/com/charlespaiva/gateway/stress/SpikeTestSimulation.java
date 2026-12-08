package com.charlespaiva.gateway.stress;

import io.gatling.javaapi.core.ScenarioBuilder;

import java.util.UUID;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

public class SpikeTestSimulation extends BaseSimulation {

    private final ScenarioBuilder scenario = scenario("Settlement Spike Test")
        .exec(session -> session
            .set("idempotencyKey", UUID.randomUUID().toString())
            .set("externalRef", "SPIKE-" + UUID.randomUUID().toString().substring(0, 8)))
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
                constantUsersPerSec(5).during(30),
                constantUsersPerSec(200).during(60),
                constantUsersPerSec(5).during(30)
            )
        )
        .protocols(httpProtocol)
        .assertions(
            global().responseTime().percentile(95).lt(5000),
            global().failedRequests().percent().lt(5.0)
        );
    }
}
