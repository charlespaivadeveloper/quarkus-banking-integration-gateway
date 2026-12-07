package com.charlespaiva.gateway.domain.model;

import lombok.Builder;
import lombok.NonNull;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Value
@Builder(toBuilder = true)
public class SettlementTransaction {
    @NonNull UUID id;
    @NonNull String idempotencyKey;
    @NonNull String externalReference;
    @NonNull BankAccount debtor;
    @NonNull BankAccount creditor;
    @NonNull BigDecimal amount;
    @NonNull @Builder.Default String currency = "BRL";
    @NonNull @Builder.Default SettlementStatus status = SettlementStatus.RECEIVED;
    String clearingProtocol;
    String clearingReasonCode;
    String clearingMessage;
    String requestXmlPayload;
    String responseXmlPayload;
    @NonNull String correlationId;
    @NonNull LocalDate settlementDate;
    @NonNull OffsetDateTime createdAt;
    @NonNull OffsetDateTime updatedAt;
}
