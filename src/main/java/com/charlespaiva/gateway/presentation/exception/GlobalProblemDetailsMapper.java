package com.charlespaiva.gateway.presentation.exception;

import com.charlespaiva.gateway.domain.exception.DomainBusinessException;
import com.charlespaiva.gateway.domain.exception.ResourceNotFoundException;
import com.charlespaiva.gateway.infrastructure.observability.CorrelationIdFilter;
import com.charlespaiva.gateway.presentation.dto.ProblemDetailsDto;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;
import org.jboss.logging.MDC;

import java.util.List;

@Provider
public class GlobalProblemDetailsMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(GlobalProblemDetailsMapper.class);

    @Context
    UriInfo uriInfo;

    @Override
    public Response toResponse(Throwable exception) {
        String instance = uriInfo != null ? uriInfo.getPath() : "";
        String correlationId = String.valueOf(MDC.get(CorrelationIdFilter.MDC_KEY));

        if (exception instanceof ConstraintViolationException cve) {
            List<String> violations = cve.getConstraintViolations().stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .toList();

            ProblemDetailsDto body = ProblemDetailsDto.of(
                    "https://api.charlespaiva.dev/problems/validation-error",
                    "Erro de Validacao de Contrato",
                    400,
                    "O payload enviado viola as restricoes de contrato da API.",
                    instance,
                    correlationId,
                    violations
            );
            return Response.status(Response.Status.BAD_REQUEST)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(body)
                    .build();
        }

        if (exception instanceof DomainBusinessException dbe) {
            ProblemDetailsDto body = ProblemDetailsDto.of(
                    "https://api.charlespaiva.dev/problems/" + dbe.getErrorCode().toLowerCase(),
                    "Violacao de Regra de Negocio",
                    422,
                    dbe.getMessage(),
                    instance,
                    correlationId,
                    List.of(dbe.getErrorCode())
            );
            return Response.status(422)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(body)
                    .build();
        }

        if (exception instanceof ResourceNotFoundException rnfe) {
            ProblemDetailsDto body = ProblemDetailsDto.of(
                    "https://api.charlespaiva.dev/problems/resource-not-found",
                    "Recurso Nao Encontrado",
                    404,
                    rnfe.getMessage(),
                    instance,
                    correlationId,
                    List.of()
            );
            return Response.status(Response.Status.NOT_FOUND)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(body)
                    .build();
        }

        LOG.errorf(exception, "Erro inesperado processando requisicao em %s", instance);
        ProblemDetailsDto body = ProblemDetailsDto.of(
                "https://api.charlespaiva.dev/problems/internal-error",
                "Erro Interno no Gateway de Integracao",
                500,
                "Ocorreu uma falha inesperada durante o processamento da integracao.",
                instance,
                correlationId,
                List.of()
        );
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}
