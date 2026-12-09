package com.charlespaiva.gateway.presentation.resource;

import com.charlespaiva.gateway.application.usecase.ProcessSettlementCommand;
import com.charlespaiva.gateway.application.usecase.ProcessSettlementUseCase;
import com.charlespaiva.gateway.application.usecase.QuerySettlementUseCase;
import com.charlespaiva.gateway.domain.model.BankAccount;
import com.charlespaiva.gateway.domain.model.SettlementTransaction;
import com.charlespaiva.gateway.infrastructure.observability.CorrelationIdFilter;
import com.charlespaiva.gateway.presentation.dto.CreateSettlementRequestDto;
import com.charlespaiva.gateway.presentation.dto.ProblemDetailsDto;
import com.charlespaiva.gateway.presentation.dto.ReconciliationDivergenceDto;
import com.charlespaiva.gateway.presentation.dto.SettlementResponseDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.ParameterIn;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.logging.MDC;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Path("/api/v1")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class SettlementResource {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final ProcessSettlementUseCase processSettlementUseCase;
    private final QuerySettlementUseCase querySettlementUseCase;

    @Context
    UriInfo uriInfo;

    @POST
    @Path("/settlements")
    @Tag(name = "Liquidacoes Financeiras (Settlements)")
    @Operation(
            summary = "Submete uma ordem de liquidacao financeira",
            description = "Recebe payload JSON, aplica trava de idempotencia via Idempotency-Key, converte para XML ISO 20022 (pacs.008), despacha ao sistema legado e audita no Oracle."
    )
    @APIResponses({
            @APIResponse(
                    responseCode = "202",
                    description = "Liquidacao aceita para processamento assincrono; aguarde o status final via GET {Location}",
                    content = @Content(schema = @Schema(implementation = SettlementResponseDto.class))
            ),
            @APIResponse(
                    responseCode = "200",
                    description = "Requisicao idempotente detectada; retorna resultado ja processado anteriormente",
                    content = @Content(schema = @Schema(implementation = SettlementResponseDto.class))
            ),
            @APIResponse(
                    responseCode = "400",
                    description = "Payload JSON malformado, header obrigatorio ausente ou falha de validacao de contrato",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsDto.class))
            ),
            @APIResponse(
                    responseCode = "401",
                    description = "API Key ausente ou invalida",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsDto.class))
            ),
            @APIResponse(
                    responseCode = "409",
                    description = "Chave de idempotencia ja utilizada com payload diferente",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsDto.class))
            ),
            @APIResponse(
                    responseCode = "422",
                    description = "Violacao de regra de negocio bancaria",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsDto.class))
            )
    })
    public Response createSettlement(
            @Parameter(
                    name = "Idempotency-Key",
                    in = ParameterIn.HEADER,
                    required = true,
                    description = "Chave unica fornecida pelo cliente para garantir processamento exatamente uma vez",
                    example = "idem-core-2026-0001"
            )
            @HeaderParam("Idempotency-Key") String idempotencyKey,
            @Valid @NotNull CreateSettlementRequestDto request) {

        String correlationId = String.valueOf(MDC.get(CorrelationIdFilter.MDC_KEY));

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return Response.status(400)
                    .type(PROBLEM_JSON)
                    .entity(ProblemDetailsDto.of(
                            "https://api.charlespaiva.dev/problems/missing-required-header",
                            "Header Obrigatorio Ausente",
                            400,
                            "O header Idempotency-Key e obrigatorio para operacoes de liquidacao.",
                            uriInfo.getPath(),
                            correlationId,
                            List.of("Idempotency-Key: header obrigatorio ausente ou em branco")
                    )).build();
        }

        ProcessSettlementCommand command = ProcessSettlementCommand.builder()
                .idempotencyKey(idempotencyKey.trim())
                .externalReference(request.externalReference())
                .debtor(BankAccount.builder()
                        .ispb(request.debtor().ispb())
                        .branch(request.debtor().branch())
                        .accountNumber(request.debtor().accountNumber())
                        .build())
                .creditor(BankAccount.builder()
                        .ispb(request.creditor().ispb())
                        .branch(request.creditor().branch())
                        .accountNumber(request.creditor().accountNumber())
                        .build())
                .amount(request.amount())
                .currency(request.currency())
                .settlementDate(request.settlementDate())
                .correlationId(correlationId)
                .build();

        ProcessSettlementUseCase.SettlementExecutionOutput output = processSettlementUseCase.execute(command);
        SettlementResponseDto responseDto = SettlementResponseDto.fromDomain(output.transaction(), output.idempotentReplay());

        if (output.idempotentReplay()) {
            return Response.ok(responseDto)
                    .header("Location", "/api/v1/settlements/" + responseDto.id())
                    .header("Idempotent-Replayed", "true")
                    .build();
        }

        return Response.status(202)
                .header("Location", "/api/v1/settlements/" + responseDto.id())
                .header("Retry-After", "5")
                .entity(responseDto)
                .build();
    }

    @GET
    @Path("/settlements/{id}")
    @Tag(name = "Liquidacoes Financeiras (Settlements)")
    @Operation(
            summary = "Consulta detalhes e auditoria XML de uma liquidacao por ID",
            description = "Retorna os metadados da operacao, status no canal legado e o XML ISO 20022 persistido no Oracle."
    )
    @APIResponses({
            @APIResponse(
                    responseCode = "200",
                    description = "Transacao encontrada",
                    content = @Content(schema = @Schema(implementation = SettlementResponseDto.class))
            ),
            @APIResponse(
                    responseCode = "404",
                    description = "Transacao nao encontrada para o ID informado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsDto.class))
            )
    })
    public Response getSettlementById(
            @Parameter(description = "UUID da transacao no gateway", example = "550e8400-e29b-41d4-a716-446655440000")
            @PathParam("id") UUID id) {
        SettlementTransaction transaction = querySettlementUseCase.findById(id);
        return Response.ok(SettlementResponseDto.fromDomain(transaction, false)).build();
    }

    @GET
    @Path("/reconciliation/divergences")
    @Tag(name = "Conciliacao Contabil (Oracle SQL)")
    @Operation(
            summary = "Lista divergencias de conciliacao financeira por data",
            description = "Executa consulta SQL nativa externalizada no Oracle (FULL OUTER JOIN com CTE) cruzando o ledger esperado do Core Bancario contra as liquidacoes efetivadas."
    )
    @APIResponses({
            @APIResponse(
                    responseCode = "200",
                    description = "Lista de divergencias identificadas",
                    content = @Content(schema = @Schema(implementation = ReconciliationDivergenceDto[].class))
            )
    })
    public Response getReconciliationDivergences(
            @Parameter(description = "Data contabil no formato YYYY-MM-DD", required = true, example = "2026-12-07")
            @QueryParam("date") LocalDate date,
            @Parameter(description = "Limite maximo de registros retornados (1 a 500)", example = "50")
            @QueryParam("limit") @DefaultValue("50") int limit) {

        LocalDate targetDate = date != null ? date : LocalDate.now();
        List<ReconciliationDivergenceDto> divergences = querySettlementUseCase.findDivergences(targetDate, limit)
                .stream()
                .map(ReconciliationDivergenceDto::fromDomain)
                .toList();

        return Response.ok(divergences).build();
    }
}
