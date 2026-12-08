package com.charlespaiva.gateway.stress;

import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;

import static io.gatling.javaapi.http.HttpDsl.http;

public abstract class BaseSimulation extends Simulation {

    protected static final String BASE_URL =
        System.getProperty("stress.baseUrl", "http://localhost:8080");
    protected static final String API_KEY =
        System.getProperty("stress.apiKey", "dev-banking-gateway-key-2026");

    protected static final String SETTLEMENT_BODY = """
            {
              "externalReference": "#{externalRef}",
              "debtor": {"ispb": "12345678", "branch": "0001", "accountNumber": "123456"},
              "creditor": {"ispb": "87654321", "branch": "0002", "accountNumber": "654321"},
              "amount": 1500.00,
              "currency": "BRL",
              "settlementDate": "2026-12-15"
            }
            """;

    protected final HttpProtocolBuilder httpProtocol = http
        .baseUrl(BASE_URL)
        .acceptHeader("application/json")
        .contentTypeHeader("application/json")
        .header("X-API-Key", API_KEY);
}
