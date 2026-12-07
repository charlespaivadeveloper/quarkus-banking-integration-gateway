package com.charlespaiva.gateway.application.usecase;

import com.charlespaiva.gateway.application.gateway.GatewayMetricsRecorder;
import com.charlespaiva.gateway.application.gateway.LegacyClearingGateway;
import com.charlespaiva.gateway.application.gateway.SettlementRepository;
import com.charlespaiva.gateway.domain.exception.DomainBusinessException;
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
    private final LegacyClearingGateway legacyClearingGateway;
    private final GatewayMetricsRecorder metricsRecorder;

    public SettlementExecutionOutput execute(ProcessSettlementCommand command) {
        long startNanos = System.nanoTime();

        Optional<SettlementTransaction> existing = settlementRepository.findByIdempotencyKey(command.getIdempotencyKey());
        if (existing.isPresent()) {
            metricsRecorder.recordIdempotencyHit();
            return new SettlementExecutionOutput(existing.get(), true);
        }

        validateBusinessRules(command);

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        SettlementTransaction initialTransaction = SettlementTransaction.builder()
                .id(UUID.randomUUID())
                .idempotencyKey(command.getIdempotencyKey())
                .externalReference(command.getExternalReference())
                .debtor(command.getDebtor())
                .creditor(command.getCreditor())
                .amount(command.getAmount())
                .currency(command.getCurrency())
                .status(SettlementStatus.SENT_TO_CLEARING)
                .correlationId(command.getCorrelationId())
                .settlementDate(command.getSettlementDate())
                .createdAt(now)
                .updatedAt(now)
                .build();

        SettlementTransaction persistedInitial = settlementRepository.save(initialTransaction);

        LegacyClearingGateway.ClearingExecutionResult clearingResult =
                legacyClearingGateway.submitToClearing(persistedInitial);

        SettlementTransaction finalized = persistedInitial.toBuilder()
                .status(clearingResult.status())
                .clearingProtocol(clearingResult.protocolId())
                .clearingReasonCode(clearingResult.reasonCode())
                .clearingMessage(clearingResult.message())
                .requestXmlPayload(clearingResult.requestXml())
                .responseXmlPayload(clearingResult.responseXml())
                .updatedAt(OffsetDateTime.now(ZoneOffset.UTC))
                .build();

        SettlementTransaction savedFinal = settlementRepository.save(finalized);

        long durationMillis = (System.nanoTime() - startNanos) / 1_000_000L;
        metricsRecorder.recordSettlementOutcome(savedFinal.getStatus(), durationMillis);

        return new SettlementExecutionOutput(savedFinal, false);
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
