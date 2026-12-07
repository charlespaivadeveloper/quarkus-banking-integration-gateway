package com.charlespaiva.gateway.infrastructure.integration;

import com.charlespaiva.gateway.application.gateway.LegacyClearingGateway;
import com.charlespaiva.gateway.domain.model.SettlementStatus;
import com.charlespaiva.gateway.domain.model.SettlementTransaction;
import com.charlespaiva.gateway.infrastructure.integration.Iso20022XmlPayloads.ClearingRequestDocument;
import com.charlespaiva.gateway.infrastructure.integration.Iso20022XmlPayloads.ClearingResponseXml;
import com.charlespaiva.gateway.infrastructure.integration.Iso20022XmlPayloads.CreditTransferBlock;
import com.charlespaiva.gateway.infrastructure.integration.Iso20022XmlPayloads.TransactionInfo;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.dataformat.xml.ser.ToXmlGenerator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

@ApplicationScoped
public class XmlLegacyClearingAdapter implements LegacyClearingGateway {

    private static final Logger LOG = Logger.getLogger(XmlLegacyClearingAdapter.class);

    private final LegacyClearingRestClient restClient;
    private final XmlMapper xmlMapper;

    public XmlLegacyClearingAdapter(@RestClient LegacyClearingRestClient restClient) {
        this.restClient = restClient;
        this.xmlMapper = XmlMapper.builder()
                .configure(ToXmlGenerator.Feature.WRITE_XML_DECLARATION, true)
                .build();
    }

    @Override
    public ClearingExecutionResult submitToClearing(SettlementTransaction transaction) {
        String requestXml = serializeToIso20022Xml(transaction);
        LOG.infof("Despachando XML ISO 20022 para sistema legado. externalReference=%s", transaction.getExternalReference());

        try (Response response = restClient.sendIso20022Xml(transaction.getCorrelationId(), requestXml)) {
            String rawResponseXml = response.readEntity(String.class);
            return parseClearingResponse(response.getStatus(), requestXml, rawResponseXml);
        } catch (WebApplicationException webEx) {
            String errorXml = webEx.getResponse() != null && webEx.getResponse().hasEntity()
                    ? webEx.getResponse().readEntity(String.class)
                    : "";
            int statusCode = webEx.getResponse() != null ? webEx.getResponse().getStatus() : 502;
            return parseClearingResponse(statusCode, requestXml, errorXml);
        } catch (Exception ex) {
            LOG.errorf(ex, "Falha de comunicacao com canal legado XML. externalReference=%s", transaction.getExternalReference());
            return new ClearingExecutionResult(
                    SettlementStatus.INTEGRATION_ERROR,
                    null,
                    "COMM_ERR",
                    "Erro de comunicacao ou timeout ao integrar com sistema legado XML: " + ex.getMessage(),
                    requestXml,
                    null
            );
        }
    }

    private String serializeToIso20022Xml(SettlementTransaction tx) {
        try {
            TransactionInfo txInfo = TransactionInfo.builder()
                    .endToEndId(tx.getExternalReference())
                    .amount(tx.getAmount())
                    .currency(tx.getCurrency())
                    .debtorIspb(tx.getDebtor().getIspb())
                    .debtorAccount(tx.getDebtor().getBranch() + "-" + tx.getDebtor().getAccountNumber())
                    .creditorIspb(tx.getCreditor().getIspb())
                    .creditorAccount(tx.getCreditor().getBranch() + "-" + tx.getCreditor().getAccountNumber())
                    .build();

            ClearingRequestDocument document = ClearingRequestDocument.builder()
                    .transfer(CreditTransferBlock.builder().txInfo(txInfo).build())
                    .build();

            return xmlMapper.writeValueAsString(document);
        } catch (Exception ex) {
            throw new IllegalStateException("Falha ao serializar payload ISO 20022 XML", ex);
        }
    }

    private ClearingExecutionResult parseClearingResponse(int httpStatus, String requestXml, String rawResponseXml) {
        try {
            if (rawResponseXml != null && !rawResponseXml.isBlank()) {
                ClearingResponseXml parsed = xmlMapper.readValue(rawResponseXml, ClearingResponseXml.class);
                SettlementStatus mappedStatus = "SETTLED".equalsIgnoreCase(parsed.getStatus()) && httpStatus < 300
                        ? SettlementStatus.SETTLED
                        : SettlementStatus.REJECTED;

                return new ClearingExecutionResult(
                        mappedStatus,
                        parsed.getProtocolId(),
                        parsed.getReasonCode(),
                        parsed.getMessage(),
                        requestXml,
                        rawResponseXml
                );
            }
        } catch (Exception parseEx) {
            LOG.warnf(parseEx, "Resposta XML do legado fora do contrato esperado. HTTP=%d", httpStatus);
        }

        return new ClearingExecutionResult(
                SettlementStatus.INTEGRATION_ERROR,
                null,
                "HTTP_" + httpStatus,
                "Resposta invalida ou vazia do servico legado (HTTP " + httpStatus + ")",
                requestXml,
                rawResponseXml
        );
    }
}
