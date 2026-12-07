package com.charlespaiva.gateway.application.usecase;

import com.charlespaiva.gateway.application.gateway.SettlementRepository;
import com.charlespaiva.gateway.domain.exception.ResourceNotFoundException;
import com.charlespaiva.gateway.domain.model.ReconciliationDivergence;
import com.charlespaiva.gateway.domain.model.SettlementTransaction;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
public class QuerySettlementUseCase {
    private final SettlementRepository settlementRepository;

    public SettlementTransaction findById(UUID id) {
        return settlementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transacao de liquidacao nao encontrada para o ID: " + id));
    }

    public List<ReconciliationDivergence> findDivergences(LocalDate settlementDate, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 500));
        return settlementRepository.findReconciliationDivergences(settlementDate, safeLimit);
    }
}
