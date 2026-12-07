package com.charlespaiva.gateway.application.gateway;

import com.charlespaiva.gateway.domain.model.ReconciliationDivergence;
import com.charlespaiva.gateway.domain.model.SettlementTransaction;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SettlementRepository {
    Optional<SettlementTransaction> findById(UUID id);
    Optional<SettlementTransaction> findByIdempotencyKey(String idempotencyKey);
    SettlementTransaction save(SettlementTransaction transaction);
    List<ReconciliationDivergence> findReconciliationDivergences(LocalDate settlementDate, int limit);
}
