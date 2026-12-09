package com.charlespaiva.gateway.application.gateway;

import com.charlespaiva.gateway.domain.model.SettlementOutbox;

import java.util.List;
import java.util.UUID;

public interface SettlementOutboxRepository {
    SettlementOutbox save(SettlementOutbox outbox);
    List<SettlementOutbox> findPendingForRelay(int limit);
    void markAsProcessing(UUID outboxId);
    void markAsProcessed(UUID outboxId);
    void markAsFailed(UUID outboxId, String error, int retries);
}
