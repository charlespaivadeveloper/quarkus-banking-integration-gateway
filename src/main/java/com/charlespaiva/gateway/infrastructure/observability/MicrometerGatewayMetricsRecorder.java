package com.charlespaiva.gateway.infrastructure.observability;

import com.charlespaiva.gateway.application.gateway.GatewayMetricsRecorder;
import com.charlespaiva.gateway.domain.model.SettlementStatus;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.time.Duration;

@ApplicationScoped
@RequiredArgsConstructor
public class MicrometerGatewayMetricsRecorder implements GatewayMetricsRecorder {

    private final MeterRegistry meterRegistry;

    @Override
    public void recordSettlementOutcome(SettlementStatus status, long durationMillis) {
        Counter.builder("gateway.settlement.processed.total")
                .description("Total de transacoes de liquidacao processadas por status")
                .tag("status", status.name())
                .register(meterRegistry)
                .increment();

        Timer.builder("gateway.settlement.latency")
                .description("Latencia ponta a ponta da integracao de liquidacao")
                .tag("status", status.name())
                .register(meterRegistry)
                .record(Duration.ofMillis(durationMillis));
    }

    @Override
    public void recordIdempotencyHit() {
        Counter.builder("gateway.settlement.idempotency.hits")
                .description("Requisicoes interceptadas pela trava de idempotencia")
                .register(meterRegistry)
                .increment();
    }
}
