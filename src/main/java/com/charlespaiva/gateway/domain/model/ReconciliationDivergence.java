package com.charlespaiva.gateway.domain.model;

import lombok.Builder;
import lombok.NonNull;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;

@Value
@Builder
public class ReconciliationDivergence {
    @NonNull String externalReference;
    @NonNull LocalDate settlementDate;
    BigDecimal expectedAmount;
    BigDecimal processedAmount;
    String currentStatus;
    @NonNull String divergenceType;
}
