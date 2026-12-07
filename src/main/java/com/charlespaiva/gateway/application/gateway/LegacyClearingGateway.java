package com.charlespaiva.gateway.application.gateway;

import com.charlespaiva.gateway.domain.model.SettlementStatus;
import com.charlespaiva.gateway.domain.model.SettlementTransaction;

public interface LegacyClearingGateway {
    ClearingExecutionResult submitToClearing(SettlementTransaction transaction);

    record ClearingExecutionResult(
            SettlementStatus status,
            String protocolId,
            String reasonCode,
            String message,
            String requestXml,
            String responseXml
    ) {
    }
}
