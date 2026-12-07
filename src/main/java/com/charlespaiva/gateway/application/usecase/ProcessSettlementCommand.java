package com.charlespaiva.gateway.application.usecase;

import com.charlespaiva.gateway.domain.model.BankAccount;
import lombok.Builder;
import lombok.NonNull;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;

@Value
@Builder
public class ProcessSettlementCommand {
    @NonNull String idempotencyKey;
    @NonNull String externalReference;
    @NonNull BankAccount debtor;
    @NonNull BankAccount creditor;
    @NonNull BigDecimal amount;
    @NonNull @Builder.Default String currency = "BRL";
    @NonNull LocalDate settlementDate;
    @NonNull String correlationId;
}
