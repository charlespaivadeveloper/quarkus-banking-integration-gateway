package com.charlespaiva.gateway.infrastructure.security;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class ApiKeySecurityFilter implements ContainerRequestFilter {

    public static final String API_KEY_HEADER = "X-API-Key";

    @ConfigProperty(name = "gateway.security.api-key")
    String expectedApiKey;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String path = requestContext.getUriInfo().getPath();
        if (!path.startsWith("api/") && !path.startsWith("/api/")) {
            return;
        }

        String providedKey = requestContext.getHeaderString(API_KEY_HEADER);
        if (providedKey == null || !providedKey.equals(expectedApiKey)) {
            Map<String, Object> problemDetails = Map.of(
                    "type", URI.create("https://api.charlespaiva.dev/problems/unauthorized"),
                    "title", "Falha de Autenticacao da API",
                    "status", 401,
                    "detail", "Header X-API-Key ausente ou invalido.",
                    "timestamp", OffsetDateTime.now(ZoneOffset.UTC).toString()
            );

            requestContext.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(problemDetails)
                    .build());
        }
    }
}
