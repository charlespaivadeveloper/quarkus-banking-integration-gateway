package com.charlespaiva.gateway.infrastructure.observability;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Readiness
@ApplicationScoped
public class LegacyClearingHealthCheck implements HealthCheck {

    @ConfigProperty(name = "legacy.clearing.base-url")
    String legacyBaseUrl;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();

    @Override
    public HealthCheckResponse call() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(legacyBaseUrl + "/__admin/health"))
                    .timeout(Duration.ofSeconds(2))
                    .GET()
                    .build();

            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            boolean up = response.statusCode() >= 200 && response.statusCode() < 300;
            return HealthCheckResponse.named("legacy-clearing-xml-endpoint")
                    .status(up)
                    .withData("url", legacyBaseUrl)
                    .withData("httpStatus", response.statusCode())
                    .build();
        } catch (Exception ex) {
            return HealthCheckResponse.named("legacy-clearing-xml-endpoint")
                    .down()
                    .withData("url", legacyBaseUrl)
                    .withData("error", ex.getMessage())
                    .build();
        }
    }
}
