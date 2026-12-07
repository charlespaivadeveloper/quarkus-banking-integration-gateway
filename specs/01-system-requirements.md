# SPEC 01 — Requisitos Funcionais e Regras de Negocio

## 1. Contexto
Servico de integracao financeira (`quarkus-banking-integration-gateway`) em Java 21 + Quarkus 3.17+ atuando como mediador entre o Core Bancario (REST/JSON) e o Sistema Legado de Compensacao (XML ISO 20022 `pacs.008`), com auditoria e conciliacao em Oracle Database 23ai.

## 2. Requisitos Funcionais Deterministicos
- **RF-01 (Submissao de Liquidacao — `POST /api/v1/settlements`):**
  - Autenticacao obrigatoria via header `X-API-Key`. Ausencia ou valor invalido retorna `HTTP 401` no formato RFC 7807.
  - Header `Idempotency-Key` obrigatorio. Ausencia retorna `HTTP 422` (`MISSING_IDEMPOTENCY_KEY`).
  - Se `Idempotency-Key` ja existir na tabela `TB_SETTLEMENT_TRANSACTION`, retornar imediatamente o registro persistido com `HTTP 200 OK` e `idempotentReplay: true` sem reenviar ao sistema legado.
  - Regras de dominio antes do despacho:
    1. `amount > 0.00` (caso contrario: `HTTP 400` via Bean Validation ou `HTTP 422` `INVALID_AMOUNT`).
    2. Conta pagadora (`debtor`) e recebedora (`creditor`) nao podem ter simultaneamente mesmos `ispb`, `branch` e `accountNumber` (caso contrario: `HTTP 422` `SAME_ACCOUNT_TRANSFER`).
  - Persiste estado inicial `SENT_TO_CLEARING`, converte para XML ISO 20022 e envia via `POST /legacy/clearing/iso20022/pacs008`.
  - Atualiza registro no Oracle com `status` (`SETTLED`, `REJECTED` ou `INTEGRATION_ERROR`), `clearingProtocol`, `clearingReasonCode`, `clearingMessage`, `REQUEST_XML_PAYLOAD` e `RESPONSE_XML_PAYLOAD`, retornando `HTTP 201 Created`.

- **RF-02 (Consulta de Auditoria — `GET /api/v1/settlements/{id}`):**
  - Busca por UUID. Se inexistente, retorna `HTTP 404 Not Found` (RFC 7807).

- **RF-03 (Conciliacao Contabil Oracle — `GET /api/v1/reconciliation/divergences`):**
  - Parametros: `date` (ISO `YYYY-MM-DD`, default data atual) e `limit` (`1..500`, default `50`).
  - Executa consulta SQL nativa externalizada em `src/main/resources/sql/find_reconciliation_divergences.sql` com CTE (`WITH PROCESSED_SUMMARY`) e `FULL OUTER JOIN` entre `TB_CLEARING_EXPECTED_LEDGER` e `TB_SETTLEMENT_TRANSACTION`.
  - Classifica divergencias exatamente nos codigos: `NOT_RECEIVED_FROM_CORE`, `UNEXPECTED_TRANSACTION`, `FAILED_OR_PENDING_SETTLEMENT`, `AMOUNT_MISMATCH`.

## 3. Requisitos Nao-Funcionais e Observabilidade
- Propagacao obrigatoria de `X-Correlation-Id` (gerado em UUID v4 se ausente na requisicao), devolvido no header de resposta e injetado no MDC (`correlationId`) dos logs JSON.
- Health checks em `/q/health/live` e `/q/health/ready` (verificando Oracle + endpoint legado).
- Metricas Micrometer/Prometheus em `/q/metrics`:
  - `gateway.settlement.processed.total` (tag: `status`)
  - `gateway.settlement.latency` (tag: `status`)
  - `gateway.settlement.idempotency.hits`
