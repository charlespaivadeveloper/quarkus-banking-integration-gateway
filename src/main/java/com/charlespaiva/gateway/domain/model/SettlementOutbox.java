package com.charlespaiva.gateway.domain.model;

import lombok.Builder;
import lombok.Value;

import java.time.OffsetDateTime;
import java.util.UUID;

@Value
@Builder
public class SettlementOutbox {
    UUID id;
    UUID settlementId;
    OutboxStatus status;
    int retries;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;
    OffsetDateTime processedAt;
    String lastError;
}
