package com.charlespaiva.gateway.infrastructure.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

public final class Iso20022XmlPayloads {

    private Iso20022XmlPayloads() {
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JacksonXmlRootElement(localName = "Document")
    public static final class ClearingRequestDocument {
        @JacksonXmlProperty(localName = "FIToFICstmrCdtTrf")
        private CreditTransferBlock transfer;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static final class CreditTransferBlock {
        @JacksonXmlProperty(localName = "CdtTrfTxInf")
        private TransactionInfo txInfo;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static final class TransactionInfo {
        @JacksonXmlProperty(localName = "EndToEndId")
        private String endToEndId;

        @JacksonXmlProperty(localName = "Amt")
        private BigDecimal amount;

        @JacksonXmlProperty(localName = "Ccy")
        private String currency;

        @JacksonXmlProperty(localName = "DbtrIspb")
        private String debtorIspb;

        @JacksonXmlProperty(localName = "DbtrAcct")
        private String debtorAccount;

        @JacksonXmlProperty(localName = "CdtrIspb")
        private String creditorIspb;

        @JacksonXmlProperty(localName = "CdtrAcct")
        private String creditorAccount;
    }

    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @JacksonXmlRootElement(localName = "ClearingResponse")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class ClearingResponseXml {
        @JacksonXmlProperty(localName = "ProtocolId")
        private String protocolId;

        @JacksonXmlProperty(localName = "Status")
        private String status;

        @JacksonXmlProperty(localName = "ReasonCode")
        private String reasonCode;

        @JacksonXmlProperty(localName = "Message")
        private String message;
    }
}
