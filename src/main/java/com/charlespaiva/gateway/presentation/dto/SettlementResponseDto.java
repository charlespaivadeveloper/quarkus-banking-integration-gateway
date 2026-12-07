package com.charlespaiva.gateway.presentation.dto;

import com.charlespaiva.gateway.domain.model.SettlementTransaction;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(name = "SettlementResponse", description = "Representacao canonica da transacao integrada e rastreada no gateway")
public record SettlementResponseDto(
        @Schema(description = "ID interno gerado pelo Gateway", examples = {"550e8400-e29b-41d4-a716-446655440000"})
        UUID id,

        @Schema(description = "Chave de idempotencia vinculada a requisicao", examples = {"idem-core-2026-0001"})
        String idempotencyKey,

        @Schema(description = "Identificador da transacao no Core Bancario", examples = {"CORE-TX-2026-0001"})
        String externalReference,

        @Schema(description = "Status atual da integracao", examples = {"SETTLED"})
        String status,

        @Schema(description = "Protocolo retornado pelo sistema legado de compensacao", examples = {"CLR-98A7B6C5D4E3"})
        String clearingProtocol,

        @Schema(description = "Codigo ISO/negocio de retorno do canal legado", examples = {"ACCP"})
        String clearingReasonCode,

        @Schema(description = "Mensagem detalhada do canal legado")
        String clearingMessage,

        @Schema(description = "Valor da transacao", examples = {"1500.00"})
        BigDecimal amount,

        @Schema(description = "Moeda", examples = {"BRL"})
        String currency,

        @Schema(description = "Data da liquidacao", examples = {"2026-12-07"})
        LocalDate settlementDate,

        @Schema(description = "ID de correlacao distribuida")
        String correlationId,

        @Schema(description = "Indica se a resposta foi recuperada via trava de idempotencia")
        boolean idempotentReplay,

        @Schema(description = "Payload XML ISO 20022 enviado ao legado")
        String generatedIso20022Xml,

        @Schema(description = "Timestamp de criacao UTC")
        OffsetDateTime createdAt
) {
    public static SettlementResponseDto fromDomain(SettlementTransaction tx, boolean idempotentReplay) {
        return new SettlementResponseDto(
                tx.getId(),
                tx.getIdempotencyKey(),
                tx.getExternalReference(),
                tx.getStatus().name(),
                tx.getClearingProtocol(),
                tx.getClearingReasonCode(),
                tx.getClearingMessage(),
                tx.getAmount(),
                tx.getCurrency(),
                tx.getSettlementDate(),
                tx.getCorrelationId(),
                idempotentReplay,
                tx.getRequestXmlPayload(),
                tx.getCreatedAt()
        );
    }
}
