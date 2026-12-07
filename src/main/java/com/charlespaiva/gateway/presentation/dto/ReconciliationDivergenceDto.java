package com.charlespaiva.gateway.presentation.dto;

import com.charlespaiva.gateway.domain.model.ReconciliationDivergence;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(name = "ReconciliationDivergence", description = "Resultado do cruzamento SQL no Oracle entre ledger esperado e transacoes integradas")
public record ReconciliationDivergenceDto(
        @Schema(examples = {"CORE-TX-2026-0002"})
        String externalReference,

        @Schema(examples = {"2026-12-07"})
        LocalDate settlementDate,

        @Schema(examples = {"9900.00"})
        BigDecimal expectedAmount,

        @Schema(examples = {"0.00"})
        BigDecimal processedAmount,

        @Schema(examples = {"MISSING_IN_GATEWAY"})
        String currentStatus,

        @Schema(examples = {"NOT_RECEIVED_FROM_CORE"})
        String divergenceType
) {
    public static ReconciliationDivergenceDto fromDomain(ReconciliationDivergence item) {
        return new ReconciliationDivergenceDto(
                item.getExternalReference(),
                item.getSettlementDate(),
                item.getExpectedAmount(),
                item.getProcessedAmount(),
                item.getCurrentStatus(),
                item.getDivergenceType()
        );
    }
}
