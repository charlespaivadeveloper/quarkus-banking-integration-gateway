package com.charlespaiva.gateway.infrastructure.persistence;

import com.charlespaiva.gateway.application.gateway.SettlementOutboxRepository;
import com.charlespaiva.gateway.domain.model.OutboxStatus;
import com.charlespaiva.gateway.domain.model.SettlementOutbox;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class OracleSettlementOutboxRepository implements SettlementOutboxRepository,
        PanacheRepositoryBase<SettlementOutboxEntity, String> {

    private final EntityManager entityManager;
    private final String findPendingSql;

    public OracleSettlementOutboxRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
        this.findPendingSql = loadSqlResource("sql/find_pending_outbox_records.sql");
    }

    @Override
    @Transactional
    public SettlementOutbox save(SettlementOutbox outbox) {
        SettlementOutboxEntity entity = SettlementOutboxEntity.builder()
                .id(outbox.getId().toString())
                .settlementId(outbox.getSettlementId().toString())
                .status(outbox.getStatus().name())
                .retries(outbox.getRetries())
                .createdAt(outbox.getCreatedAt())
                .updatedAt(outbox.getUpdatedAt())
                .processedAt(outbox.getProcessedAt())
                .lastError(outbox.getLastError())
                .build();
        SettlementOutboxEntity merged = entityManager.merge(entity);
        return toDomain(merged);
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<SettlementOutbox> findPendingForRelay(int limit) {
        Query query = entityManager.createNativeQuery(findPendingSql, SettlementOutboxEntity.class);
        query.setParameter("limit", limit);
        List<SettlementOutboxEntity> rows = query.getResultList();
        return rows.stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional
    public void markAsProcessing(UUID outboxId) {
        entityManager.createQuery(
                "UPDATE SettlementOutboxEntity o SET o.status = :status, o.updatedAt = :now WHERE o.id = :id")
                .setParameter("status", OutboxStatus.PROCESSING.name())
                .setParameter("now", OffsetDateTime.now(ZoneOffset.UTC))
                .setParameter("id", outboxId.toString())
                .executeUpdate();
    }

    @Override
    @Transactional
    public void markAsProcessed(UUID outboxId) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        entityManager.createQuery(
                "UPDATE SettlementOutboxEntity o SET o.status = :status, o.processedAt = :now, o.updatedAt = :now WHERE o.id = :id")
                .setParameter("status", OutboxStatus.PROCESSED.name())
                .setParameter("now", now)
                .setParameter("id", outboxId.toString())
                .executeUpdate();
    }

    @Override
    @Transactional
    public void markAsFailed(UUID outboxId, String error, int retries) {
        entityManager.createQuery(
                "UPDATE SettlementOutboxEntity o SET o.status = :status, o.lastError = :error, o.retries = :retries, o.updatedAt = :now WHERE o.id = :id")
                .setParameter("status", OutboxStatus.FAILED.name())
                .setParameter("error", error != null && error.length() > 2000 ? error.substring(0, 2000) : error)
                .setParameter("retries", retries)
                .setParameter("now", OffsetDateTime.now(ZoneOffset.UTC))
                .setParameter("id", outboxId.toString())
                .executeUpdate();
    }

    private SettlementOutbox toDomain(SettlementOutboxEntity entity) {
        return SettlementOutbox.builder()
                .id(UUID.fromString(entity.getId()))
                .settlementId(UUID.fromString(entity.getSettlementId()))
                .status(OutboxStatus.valueOf(entity.getStatus()))
                .retries(entity.getRetries())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .processedAt(entity.getProcessedAt())
                .lastError(entity.getLastError())
                .build();
    }

    private String loadSqlResource(String classpathLocation) {
        try (InputStream stream = Thread.currentThread().getContextClassLoader().getResourceAsStream(classpathLocation)) {
            if (stream == null) {
                throw new IllegalStateException("Arquivo SQL nao encontrado no classpath: " + classpathLocation);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Falha ao carregar arquivo SQL: " + classpathLocation, ex);
        }
    }
}
