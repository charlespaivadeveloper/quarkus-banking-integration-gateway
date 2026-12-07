package com.charlespaiva.gateway.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(name = "CreateSettlementRequest", description = "Payload JSON recebido do Core Bancario para envio ao canal de liquidacao XML")
public record CreateSettlementRequestDto(
        @NotBlank(message = "externalReference e obrigatoria")
        @Size(max = 64, message = "externalReference deve ter no maximo 64 caracteres")
        @Schema(description = "Identificador unico da transacao no Core Bancario", examples = {"CORE-TX-2026-0001"}, required = true)
        String externalReference,

        @NotNull(message = "debtor e obrigatorio")
        @Valid
        @Schema(description = "Conta bancaria pagadora (Debtor)", required = true)
        AccountPayloadDto debtor,

        @NotNull(message = "creditor e obrigatorio")
        @Valid
        @Schema(description = "Conta bancaria recebedora (Creditor)", required = true)
        AccountPayloadDto creditor,

        @NotNull(message = "amount e obrigatorio")
        @DecimalMin(value = "0.01", message = "amount deve ser no minimo 0.01")
        @Schema(description = "Valor monetario da operacao", examples = {"1500.00"}, required = true)
        BigDecimal amount,

        @NotBlank(message = "currency e obrigatoria")
        @Pattern(regexp = "^[A-Z]{3}$", message = "currency deve seguir padrao ISO 4217 (ex: BRL)")
        @Schema(description = "Moeda ISO 4217", examples = {"BRL"}, required = true)
        String currency,

        @NotNull(message = "settlementDate e obrigatoria")
        @Schema(description = "Data contabil da liquidacao (YYYY-MM-DD)", examples = {"2026-12-07"}, required = true)
        LocalDate settlementDate
) {
}
