package com.charlespaiva.gateway.infrastructure.config;

import com.charlespaiva.gateway.application.gateway.GatewayMetricsRecorder;
import com.charlespaiva.gateway.application.gateway.LegacyClearingGateway;
import com.charlespaiva.gateway.application.gateway.SettlementRepository;
import com.charlespaiva.gateway.application.usecase.ProcessSettlementUseCase;
import com.charlespaiva.gateway.application.usecase.QuerySettlementUseCase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class UseCaseBeanProducer {

    @Produces
    @ApplicationScoped
    public ProcessSettlementUseCase processSettlementUseCase(
            SettlementRepository settlementRepository,
            LegacyClearingGateway legacyClearingGateway,
            GatewayMetricsRecorder metricsRecorder) {
        return new ProcessSettlementUseCase(settlementRepository, legacyClearingGateway, metricsRecorder);
    }

    @Produces
    @ApplicationScoped
    public QuerySettlementUseCase querySettlementUseCase(SettlementRepository settlementRepository) {
        return new QuerySettlementUseCase(settlementRepository);
    }
}
