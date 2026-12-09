package com.charlespaiva.gateway.infrastructure.outbox;

import com.charlespaiva.gateway.application.gateway.GatewayMetricsRecorder;
import com.charlespaiva.gateway.application.gateway.LegacyClearingGateway;
import com.charlespaiva.gateway.application.gateway.SettlementOutboxRepository;
import com.charlespaiva.gateway.application.gateway.SettlementRepository;
import com.charlespaiva.gateway.domain.model.SettlementOutbox;
import com.charlespaiva.gateway.domain.model.SettlementTransaction;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.jboss.logging.Logger;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.TimeUnit;

@ApplicationScoped
public class OutboxRelayJob {

    private static final Logger LOG = Logger.getLogger(OutboxRelayJob.class);
    private static final int BATCH_SIZE = 10;

    @Inject
    SettlementOutboxRepository outboxRepository;

    @Inject
    SettlementRepository settlementRepository;

    @Inject
    LegacyClearingGateway legacyClearingGateway;

    @Inject
    GatewayMetricsRecorder metricsRecorder;

    @Scheduled(every = "5s", delay = 10, delayUnit = TimeUnit.SECONDS)
    @Transactional
    void relay() {
        List<SettlementOutbox> pending = outboxRepository.findPendingForRelay(BATCH_SIZE);
        if (pending.isEmpty()) {
            return;
        }
        LOG.debugf("OutboxRelayJob: processando %d registro(s) pendente(s)", pending.size());
        pending.stream().forEach(this::processOne);
    }

    private void processOne(SettlementOutbox outbox) {
        outboxRepository.markAsProcessing(outbox.getId());
        try {
            SettlementTransaction tx = settlementRepository.findById(outbox.getSettlementId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Settlement nao encontrado no relay: " + outbox.getSettlementId()));

            long startNanos = System.nanoTime();
            LegacyClearingGateway.ClearingExecutionResult result = legacyClearingGateway.submitToClearing(tx);
            long durationMillis = (System.nanoTime() - startNanos) / 1_000_000L;

            SettlementTransaction finalized = tx.toBuilder()
                    .status(result.status())
                    .clearingProtocol(result.protocolId())
                    .clearingReasonCode(result.reasonCode())
                    .clearingMessage(result.message())
                    .requestXmlPayload(result.requestXml())
                    .responseXmlPayload(result.responseXml())
                    .updatedAt(OffsetDateTime.now(ZoneOffset.UTC))
                    .build();

            settlementRepository.save(finalized);
            outboxRepository.markAsProcessed(outbox.getId());
            metricsRecorder.recordSettlementOutcome(finalized.getStatus(), durationMillis);

            LOG.infof("OutboxRelayJob: settlement %s processado com status %s",
                    outbox.getSettlementId(), finalized.getStatus());

        } catch (Exception ex) {
            LOG.errorf(ex, "OutboxRelayJob: falha ao processar outbox record %s (tentativa %d)",
                    outbox.getId(), outbox.getRetries() + 1);
            outboxRepository.markAsFailed(outbox.getId(), ex.getMessage(), outbox.getRetries() + 1);
        }
    }
}
