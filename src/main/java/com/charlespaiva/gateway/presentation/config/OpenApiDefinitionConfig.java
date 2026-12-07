package com.charlespaiva.gateway.presentation.config;

import jakarta.ws.rs.core.Application;
import org.eclipse.microprofile.openapi.annotations.OpenAPIDefinition;
import org.eclipse.microprofile.openapi.annotations.enums.SecuritySchemeIn;
import org.eclipse.microprofile.openapi.annotations.enums.SecuritySchemeType;
import org.eclipse.microprofile.openapi.annotations.info.Contact;
import org.eclipse.microprofile.openapi.annotations.info.Info;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.security.SecurityScheme;
import org.eclipse.microprofile.openapi.annotations.servers.Server;

@OpenAPIDefinition(
        info = @Info(
                title = "Banking Integration Gateway API",
                version = "1.0.0",
                description = "API de integracao corporativa construida em Java 21 + Quarkus para orquestracao de liquidacoes financeiras (JSON <-> XML ISO 20022) e conciliacao contabil em Oracle Database.",
                contact = @Contact(
                        name = "Charles Paiva - Senior Software Engineer & Architect",
                        url = "https://github.com/charlespaivadeveloper"
                )
        ),
        servers = {
                @Server(url = "http://localhost:8080", description = "Ambiente Local Quarkus")
        },
        security = @SecurityRequirement(name = "ApiKeyAuth")
)
@SecurityScheme(
        securitySchemeName = "ApiKeyAuth",
        type = SecuritySchemeType.APIKEY,
        in = SecuritySchemeIn.HEADER,
        apiKeyName = "X-API-Key",
        description = "Chave de autenticacao de cliente consumidor (ex: dev-banking-gateway-key-2026)"
)
public class OpenApiDefinitionConfig extends Application {
}
