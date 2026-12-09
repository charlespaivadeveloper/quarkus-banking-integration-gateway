package com.charlespaiva.gateway.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Entity
@Table(name = "TB_SETTLEMENT_OUTBOX")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementOutboxEntity {

    @Id
    @Column(name = "ID", length = 36, nullable = false)
    private String id;

    @Column(name = "SETTLEMENT_ID", length = 36, nullable = false)
    private String settlementId;

    @Column(name = "STATUS", length = 20, nullable = false)
    private String status;

    @Column(name = "RETRIES", nullable = false)
    private int retries;

    @Column(name = "CREATED_AT", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "UPDATED_AT", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "PROCESSED_AT")
    private OffsetDateTime processedAt;

    @Column(name = "LAST_ERROR", length = 2000)
    private String lastError;
}
