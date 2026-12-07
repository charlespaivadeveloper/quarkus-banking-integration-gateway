package com.charlespaiva.gateway.application.gateway;

import com.charlespaiva.gateway.domain.model.SettlementStatus;

public interface GatewayMetricsRecorder {
    void recordSettlementOutcome(SettlementStatus status, long durationMillis);
    void recordIdempotencyHit();
}
