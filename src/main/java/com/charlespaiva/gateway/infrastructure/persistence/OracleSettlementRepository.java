package com.charlespaiva.gateway.infrastructure.persistence;

import com.charlespaiva.gateway.application.gateway.SettlementRepository;
import com.charlespaiva.gateway.domain.model.BankAccount;
import com.charlespaiva.gateway.domain.model.ReconciliationDivergence;
import com.charlespaiva.gateway.domain.model.SettlementStatus;
import com.charlespaiva.gateway.domain.model.SettlementTransaction;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class OracleSettlementRepository implements SettlementRepository, PanacheRepositoryBase<SettlementTransactionEntity, String> {

    private final EntityManager entityManager;
    private final String reconciliationSql;

    public OracleSettlementRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
        this.reconciliationSql = loadSqlResource("sql/find_reconciliation_divergences.sql");
    }

    @Override
    public Optional<SettlementTransaction> findById(UUID id) {
        return find("id", id.toString())
                .firstResultOptional()
                .map(this::toDomain);
    }

    @Override
    public Optional<SettlementTransaction> findByIdempotencyKey(String idempotencyKey) {
        return find("idempotencyKey", idempotencyKey)
                .firstResultOptional()
                .map(this::toDomain);
    }

    @Override
    @Transactional
    public SettlementTransaction save(SettlementTransaction tx) {
        SettlementTransactionEntity entity = SettlementTransactionEntity.builder()
                .id(tx.getId().toString())
                .idempotencyKey(tx.getIdempotencyKey())
                .externalReference(tx.getExternalReference())
                .debtorIspb(tx.getDebtor().getIspb())
                .debtorBranch(tx.getDebtor().getBranch())
                .debtorAccount(tx.getDebtor().getAccountNumber())
                .creditorIspb(tx.getCreditor().getIspb())
                .creditorBranch(tx.getCreditor().getBranch())
                .creditorAccount(tx.getCreditor().getAccountNumber())
                .amount(tx.getAmount())
                .currency(tx.getCurrency())
                .status(tx.getStatus().name())
                .clearingProtocol(tx.getClearingProtocol())
                .clearingReasonCode(tx.getClearingReasonCode())
                .clearingMessage(tx.getClearingMessage())
                .requestXmlPayload(tx.getRequestXmlPayload())
                .responseXmlPayload(tx.getResponseXmlPayload())
                .correlationId(tx.getCorrelationId())
                .settlementDate(tx.getSettlementDate())
                .createdAt(tx.getCreatedAt())
                .updatedAt(tx.getUpdatedAt())
                .build();

        SettlementTransactionEntity merged = entityManager.merge(entity);
        return toDomain(merged);
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<ReconciliationDivergence> findReconciliationDivergences(LocalDate settlementDate, int limit) {
        Query nativeQuery = entityManager.createNativeQuery(reconciliationSql);
        nativeQuery.setParameter("settlementDate", Date.valueOf(settlementDate));
        nativeQuery.setParameter("maxRows", limit);

        List<Object[]> rows = nativeQuery.getResultList();
        return rows.stream()
                .map(this::mapRowToDivergence)
                .toList();
    }

    private ReconciliationDivergence mapRowToDivergence(Object[] row) {
        return ReconciliationDivergence.builder()
                .externalReference((String) row[0])
                .settlementDate(toLocalDate(row[1]))
                .expectedAmount((BigDecimal) row[2])
                .processedAmount((BigDecimal) row[3])
                .currentStatus((String) row[4])
                .divergenceType((String) row[5])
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

    private LocalDate toLocalDate(Object dbValue) {
        if (dbValue instanceof java.sql.Timestamp ts) {
            return ts.toLocalDateTime().toLocalDate();
        }
        if (dbValue instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        return LocalDate.parse(dbValue.toString().substring(0, 10));
    }

    private SettlementTransaction toDomain(SettlementTransactionEntity entity) {
        return SettlementTransaction.builder()
                .id(UUID.fromString(entity.getId()))
                .idempotencyKey(entity.getIdempotencyKey())
                .externalReference(entity.getExternalReference())
                .debtor(BankAccount.builder()
                        .ispb(entity.getDebtorIspb())
                        .branch(entity.getDebtorBranch())
                        .accountNumber(entity.getDebtorAccount())
                        .build())
                .creditor(BankAccount.builder()
                        .ispb(entity.getCreditorIspb())
                        .branch(entity.getCreditorBranch())
                        .accountNumber(entity.getCreditorAccount())
                        .build())
                .amount(entity.getAmount())
                .currency(entity.getCurrency())
                .status(SettlementStatus.valueOf(entity.getStatus()))
                .clearingProtocol(entity.getClearingProtocol())
                .clearingReasonCode(entity.getClearingReasonCode())
                .clearingMessage(entity.getClearingMessage())
                .requestXmlPayload(entity.getRequestXmlPayload())
                .responseXmlPayload(entity.getResponseXmlPayload())
                .correlationId(entity.getCorrelationId())
                .settlementDate(entity.getSettlementDate())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
