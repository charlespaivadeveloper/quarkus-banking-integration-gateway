package com.charlespaiva.gateway.application.usecase;

import com.charlespaiva.gateway.application.gateway.GatewayMetricsRecorder;
import com.charlespaiva.gateway.application.gateway.SettlementOutboxRepository;
import com.charlespaiva.gateway.application.gateway.SettlementRepository;
import com.charlespaiva.gateway.domain.exception.DomainBusinessException;
import com.charlespaiva.gateway.domain.exception.IdempotencyConflictException;
import com.charlespaiva.gateway.domain.model.OutboxStatus;
import com.charlespaiva.gateway.domain.model.SettlementOutbox;
import com.charlespaiva.gateway.domain.model.SettlementStatus;
import com.charlespaiva.gateway.domain.model.SettlementTransaction;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
public class ProcessSettlementUseCase {
    private final SettlementRepository settlementRepository;
    private final SettlementOutboxRepository outboxRepository;
    private final GatewayMetricsRecorder metricsRecorder;

    public SettlementExecutionOutput execute(ProcessSettlementCommand command) {
        Optional<SettlementTransaction> existing = settlementRepository.findByIdempotencyKey(command.getIdempotencyKey());
        if (existing.isPresent()) {
            SettlementTransaction tx = existing.get();
            if (!isPayloadEquivalent(tx, command)) {
                throw new IdempotencyConflictException(command.getIdempotencyKey());
            }
            metricsRecorder.recordIdempotencyHit();
            return new SettlementExecutionOutput(tx, true);
        }

        validateBusinessRules(command);

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        UUID settlementId = UUID.randomUUID();

        SettlementTransaction initialTransaction = SettlementTransaction.builder()
                .id(settlementId)
                .idempotencyKey(command.getIdempotencyKey())
                .externalReference(command.getExternalReference())
                .debtor(command.getDebtor())
                .creditor(command.getCreditor())
                .amount(command.getAmount())
                .currency(command.getCurrency())
                .status(SettlementStatus.RECEIVED)
                .correlationId(command.getCorrelationId())
                .settlementDate(command.getSettlementDate())
                .createdAt(now)
                .updatedAt(now)
                .build();

        SettlementTransaction persisted = settlementRepository.save(initialTransaction);

        outboxRepository.save(SettlementOutbox.builder()
                .id(UUID.randomUUID())
                .settlementId(persisted.getId())
                .status(OutboxStatus.PENDING)
                .retries(0)
                .createdAt(now)
                .updatedAt(now)
                .build());

        return new SettlementExecutionOutput(persisted, false);
    }

    private boolean isPayloadEquivalent(SettlementTransaction tx, ProcessSettlementCommand command) {
        return tx.getExternalReference().equals(command.getExternalReference())
                && tx.getAmount().compareTo(command.getAmount()) == 0
                && tx.getDebtor().getIspb().equals(command.getDebtor().getIspb())
                && tx.getDebtor().getAccountNumber().equals(command.getDebtor().getAccountNumber())
                && tx.getCreditor().getIspb().equals(command.getCreditor().getIspb())
                && tx.getCreditor().getAccountNumber().equals(command.getCreditor().getAccountNumber());
    }

    private void validateBusinessRules(ProcessSettlementCommand command) {
        if (command.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new DomainBusinessException("INVALID_AMOUNT", "O valor da liquidacao deve ser maior que zero.");
        }
        boolean sameAccount = command.getDebtor().getIspb().equals(command.getCreditor().getIspb())
                && command.getDebtor().getBranch().equals(command.getCreditor().getBranch())
                && command.getDebtor().getAccountNumber().equals(command.getCreditor().getAccountNumber());
        if (sameAccount) {
            throw new DomainBusinessException("SAME_ACCOUNT_TRANSFER", "Conta pagadora e recebedora nao podem ser identicas.");
        }
    }

    public record SettlementExecutionOutput(SettlementTransaction transaction, boolean idempotentReplay) {
    }
}
