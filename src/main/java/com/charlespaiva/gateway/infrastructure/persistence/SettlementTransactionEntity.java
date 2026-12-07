package com.charlespaiva.gateway.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "TB_SETTLEMENT_TRANSACTION")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementTransactionEntity {

    @Id
    @Column(name = "ID", length = 36, nullable = false)
    private String id;

    @Column(name = "IDEMPOTENCY_KEY", length = 100, nullable = false, unique = true)
    private String idempotencyKey;

    @Column(name = "EXTERNAL_REFERENCE", length = 64, nullable = false)
    private String externalReference;

    @Column(name = "DEBTOR_ISPB", length = 8, nullable = false)
    private String debtorIspb;

    @Column(name = "DEBTOR_BRANCH", length = 10, nullable = false)
    private String debtorBranch;

    @Column(name = "DEBTOR_ACCOUNT", length = 20, nullable = false)
    private String debtorAccount;

    @Column(name = "CREDITOR_ISPB", length = 8, nullable = false)
    private String creditorIspb;

    @Column(name = "CREDITOR_BRANCH", length = 10, nullable = false)
    private String creditorBranch;

    @Column(name = "CREDITOR_ACCOUNT", length = 20, nullable = false)
    private String creditorAccount;

    @Column(name = "AMOUNT", precision = 19, scale = 2, nullable = false)
    private BigDecimal amount;

    @Column(name = "CURRENCY", length = 3, nullable = false)
    private String currency;

    @Column(name = "STATUS", length = 25, nullable = false)
    private String status;

    @Column(name = "CLEARING_PROTOCOL", length = 40)
    private String clearingProtocol;

    @Column(name = "CLEARING_REASON_CODE", length = 15)
    private String clearingReasonCode;

    @Column(name = "CLEARING_MESSAGE", length = 255)
    private String clearingMessage;

    @Lob
    @Column(name = "REQUEST_XML_PAYLOAD")
    private String requestXmlPayload;

    @Lob
    @Column(name = "RESPONSE_XML_PAYLOAD")
    private String responseXmlPayload;

    @Column(name = "CORRELATION_ID", length = 64, nullable = false)
    private String correlationId;

    @Column(name = "SETTLEMENT_DATE", nullable = false)
    private LocalDate settlementDate;

    @Column(name = "CREATED_AT", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "UPDATED_AT", nullable = false)
    private OffsetDateTime updatedAt;
}
