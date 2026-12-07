package com.charlespaiva.gateway.integration;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.testcontainers.oracle.OracleContainer;

import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingXPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;

public class OracleAndWireMockTestResource implements QuarkusTestResourceLifecycleManager {

    private OracleContainer oracleContainer;
    private WireMockServer wireMockServer;

    @Override
    public Map<String, String> start() {
        oracleContainer = new OracleContainer("gvenzl/oracle-free:23-slim")
                .withDatabaseName("FREEPDB1")
                .withUsername("gateway_user")
                .withPassword("GatewayUser2026");
        oracleContainer.start();

        wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMockServer.start();

        wireMockServer.stubFor(post(urlEqualTo("/legacy/clearing/iso20022/pacs008"))
                .withHeader("Content-Type", containing("application/xml"))
                .withRequestBody(matchingXPath("/Document/FIToFICstmrCdtTrf/CdtTrfTxInf[Amt <= 50000.00]"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/xml")
                        .withBody("<?xml version=\"1.0\" encoding=\"UTF-8\"?><ClearingResponse><ProtocolId>CLR-TEST-001</ProtocolId><Status>SETTLED</Status><ReasonCode>ACCP</ReasonCode><Message>Liquidado com sucesso</Message></ClearingResponse>")));

        return Map.of(
                "quarkus.datasource.jdbc.url", oracleContainer.getJdbcUrl(),
                "quarkus.datasource.username", oracleContainer.getUsername(),
                "quarkus.datasource.password", oracleContainer.getPassword(),
                "legacy.clearing.base-url", wireMockServer.baseUrl()
        );
    }

    @Override
    public void stop() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
        if (oracleContainer != null) {
            oracleContainer.stop();
        }
    }
}
