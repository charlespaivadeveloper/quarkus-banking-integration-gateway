package com.charlespaiva.gateway.domain.model;

public enum SettlementStatus {
    RECEIVED,
    SENT_TO_CLEARING,
    SETTLED,
    REJECTED,
    INTEGRATION_ERROR
}
