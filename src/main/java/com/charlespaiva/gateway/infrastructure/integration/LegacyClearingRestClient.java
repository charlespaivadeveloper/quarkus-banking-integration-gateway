package com.charlespaiva.gateway.infrastructure.integration;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@Path("/legacy/clearing/iso20022")
@RegisterRestClient(configKey = "legacy-clearing-client")
public interface LegacyClearingRestClient {

    @POST
    @Path("/pacs008")
    @Consumes(MediaType.APPLICATION_XML)
    @Produces(MediaType.APPLICATION_XML)
    Response sendIso20022Xml(
            @HeaderParam("X-Correlation-Id") String correlationId,
            String xmlPayload
    );
}
