package com.charlespaiva.gateway.presentation.dto;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Schema(name = "ProblemDetails", description = "Contrato padrao de erro HTTP conforme RFC 7807")
public record ProblemDetailsDto(
        @Schema(examples = {"https://api.charlespaiva.dev/problems/validation-error"})
        String type,

        @Schema(examples = {"Erro de Validacao de Contrato"})
        String title,

        @Schema(examples = {"400"})
        int status,

        @Schema(examples = {"Um ou mais campos do payload JSON violam o contrato OpenAPI."})
        String detail,

        @Schema(examples = {"/api/v1/settlements"})
        String instance,

        String correlationId,

        OffsetDateTime timestamp,

        List<String> violations
) {
    public static ProblemDetailsDto of(
            String type,
            String title,
            int status,
            String detail,
            String instance,
            String correlationId,
            List<String> violations) {
        return new ProblemDetailsDto(
                type,
                title,
                status,
                detail,
                instance,
                correlationId,
                OffsetDateTime.now(ZoneOffset.UTC),
                violations == null ? List.of() : violations
        );
    }
}
