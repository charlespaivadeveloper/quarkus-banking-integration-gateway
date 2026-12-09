# Quarkus Banking Integration Gateway (SDD + Clean Architecture + Lombok)

Projeto de referencia em **Java 21 + Quarkus 3.17**, projetado para integracoes financeiras de alta confiabilidade entre APIs **REST/JSON** e sistemas legados **XML (ISO 20022)**, com banco de dados **Oracle 23ai**, **Swagger/OpenAPI**, **Postman**, **Observabilidade** e governanca **Spec-Driven Development (SDD)** para Claude Code.

---

## Arquitetura do Sistema (C4 Model)

> Fonte oficial Structurizr DSL disponivel em [`docs/architecture/workspace.dsl`](docs/architecture/workspace.dsl).

```mermaid
C4Container
    title Arquitetura C4 - Quarkus Banking Integration Gateway

    Person(coreBanking, "Sistema Core Bancario", "Envia ordens de liquidacao REST/JSON")
    Person(analyst, "Analista de Conciliacao", "Consulta divergencias e metricas")

    System_Boundary(gatewayBoundary, "Banking Integration Gateway") {
        Container(quarkusApi, "Quarkus Integration API", "Java 21, Quarkus 3.17, Lombok", "Clean Architecture (4 camadas): REST v1, traducao JSON <-> XML ISO 20022, idempotencia e observabilidade")
        ContainerDb(oracleDb, "Oracle Database 23ai", "Oracle Free / Flyway", "TB_SETTLEMENT_TRANSACTION (XML CLOBs), TB_SETTLEMENT_OUTBOX (Outbox Pattern) e TB_CLEARING_EXPECTED_LEDGER")
    }

    System_Ext(legacyClearing, "Sistema Legado Clearing", "Compensacao interbancaria via XML ISO 20022 (pacs.008)")
    System_Ext(prometheus, "Prometheus", "Coleta metricas Micrometer (/q/metrics)")

    Rel(coreBanking, quarkusApi, "POST /api/v1/settlements", "HTTPS / JSON + X-API-Key")
    Rel(analyst, quarkusApi, "GET /api/v1/reconciliation/divergences", "HTTPS / JSON")
    Rel(quarkusApi, oracleDb, "Persiste auditoria e executa CTE SQL", "Oracle JDBC Thin")
    Rel(quarkusApi, legacyClearing, "Envia Document XML ISO 20022", "HTTP POST (application/xml)")
    Rel(prometheus, quarkusApi, "Scrape de metricas", "HTTP GET /q/metrics")
```

---

## Fluxo de Integracao e Conciliacao (Sequence Diagram)

> Fonte editavel para SequenceDiagram.org disponivel em [`docs/architecture/sequence-diagram.txt`](docs/architecture/sequence-diagram.txt).

```mermaid
sequenceDiagram
    autonumber
    actor Core as Core Bancario (REST)
    participant Filters as CorrelationId & ApiKey Filters
    participant Resource as SettlementResource (Presentation)
    participant UseCase as ProcessSettlementUseCase (Application)
    participant Repo as OracleSettlementRepository (Infra)
    participant Oracle as Oracle DB 23ai
    participant XmlAdapter as XmlLegacyClearingAdapter (Infra)
    participant Legacy as Sistema Legado (XML ISO 20022)
    participant Metrics as Micrometer Metrics

    Note over Core,Metrics: 1. Submissao de Liquidacao Financeira (POST /api/v1/settlements) — Outbox Pattern

    Core->>+Filters: POST /api/v1/settlements (JSON + X-API-Key + Idempotency-Key)
    Filters->>Filters: Injeta X-Correlation-Id no MDC e valida X-API-Key

    alt API Key ausente ou invalida
        Filters-->>Core: HTTP 401 Unauthorized (RFC 9457 ProblemDetails)
    else Autenticado com sucesso
        Filters->>+Resource: Encaminha requisicao autenticada
        deactivate Filters
        Resource->>Resource: Valida Bean Validation (@Valid) e Idempotency-Key
        Resource->>+UseCase: execute(ProcessSettlementCommand)

        UseCase->>+Repo: findByIdempotencyKey(idempotencyKey)
        Repo->>Oracle: SELECT * FROM TB_SETTLEMENT_TRANSACTION WHERE IDEMPOTENCY_KEY = :key
        Oracle-->>Repo: Optional<SettlementTransaction>
        Repo-->>-UseCase: Resultado

        alt Replay Idempotente (Chave ja processada)
            UseCase->>Metrics: recordIdempotencyHit()
            UseCase-->>Resource: SettlementExecutionOutput(tx, idempotentReplay=true)
            Resource-->>Core: HTTP 200 OK (JSON + Idempotent-Replayed: true + Location)
        else Nova Transacao
            UseCase->>UseCase: validateBusinessRules() (amount > 0 e debtor != creditor)
            UseCase->>+Repo: save(tx [status=RECEIVED])
            Repo->>Oracle: MERGE INTO TB_SETTLEMENT_TRANSACTION
            Oracle-->>Repo: PersistedEntity
            Repo-->>-UseCase: persisted

            UseCase->>+OutboxRepo: save(outbox [PENDING])
            OutboxRepo->>Oracle: INSERT INTO TB_SETTLEMENT_OUTBOX
            Oracle-->>OutboxRepo: OutboxEntity
            OutboxRepo-->>-UseCase: SettlementOutbox

            UseCase-->>-Resource: SettlementExecutionOutput(persisted, idempotentReplay=false)
            Resource-->>Core: HTTP 202 Accepted (JSON + Location + Retry-After: 5)
        end
    end

    Note over Core,Metrics: 2. Processamento Assincrono — OutboxRelayJob (@Scheduled every=5s)

    loop A cada 5 segundos
        OutboxRelayJob->>+OutboxRepo: findPendingForRelay(10)
        OutboxRepo->>Oracle: SELECT FROM TB_SETTLEMENT_OUTBOX WHERE STATUS='PENDING'
        Oracle-->>OutboxRepo: List<SettlementOutbox>
        OutboxRepo-->>-OutboxRelayJob: pendingRecords

        loop Para cada outbox record pendente
            OutboxRelayJob->>OutboxRepo: markAsProcessing(outboxId)
            OutboxRelayJob->>+Repo: findById(settlementId)
            Repo-->>-OutboxRelayJob: SettlementTransaction

            OutboxRelayJob->>+XmlAdapter: submitToClearing(tx)
            Note over XmlAdapter: @Timeout(10s) @Retry(2x, 500ms+jitter)<br/>@CircuitBreaker(50% threshold, delay=30s)<br/>@Fallback(clearingFallback)

            alt Legado disponivel
                XmlAdapter->>+Legacy: POST /legacy/clearing/iso20022/pacs008 (application/xml)
                alt Valor <= R$ 50.000,00
                    Legacy-->>XmlAdapter: HTTP 200 OK (SETTLED / ACCP)
                else Valor > R$ 50.000,00
                    Legacy-->>XmlAdapter: HTTP 422 (REJECTED / AM02)
                end
                deactivate Legacy
                XmlAdapter-->>-OutboxRelayJob: ClearingExecutionResult(SETTLED/REJECTED)
            else Legado inacessivel
                Note over XmlAdapter: clearingFallback() — INTEGRATION_ERROR
                XmlAdapter-->>-OutboxRelayJob: ClearingExecutionResult(INTEGRATION_ERROR, CB_OPEN)
            end

            OutboxRelayJob->>Repo: save(tx [SETTLED/REJECTED/INTEGRATION_ERROR + XML CLOBs])
            OutboxRelayJob->>OutboxRepo: markAsProcessed(outboxId)
            OutboxRelayJob->>Metrics: recordSettlementOutcome(status, durationMillis)
        end
    end

    Note over Core,Metrics: 3. Conciliacao Contabil Oracle (GET /api/v1/reconciliation/divergences)

    Core->>+Filters: GET /api/v1/reconciliation/divergences?date=2026-12-07
    Filters->>+Resource: Autenticado
    deactivate Filters
    Resource->>+Repo: findReconciliationDivergences(date, limit)
    Repo->>Oracle: Executa sql/find_reconciliation_divergences.sql (CTE + FULL OUTER JOIN)
    Oracle-->>Repo: Divergencias identificadas
    Repo-->>-Resource: List<ReconciliationDivergence>
    Resource-->>-Core: HTTP 200 OK (List<ReconciliationDivergenceDto>)
```

---

## Estrutura de Pastas

```text
├── .claude/             # Slash commands (/implement-feature, /verify-sdd) e permissoes deterministicas
├── specs/               # Fonte unica da verdade (Requisitos, OpenAPI YAML, XSD ISO 20022 e Schema Oracle)
├── docs/architecture/   # Modelos C4 (Structurizr DSL) e SequenceDiagram.org
├── docker/              # Oracle 23ai Free + WireMock XML + Prometheus
├── postman/             # Collection com testes funcionais/contrato JS + Environment local
├── src/main/
│   ├── java/com/charlespaiva/gateway/
│   │   ├── BankingGatewayApplication.java  # Ponto de entrada explicito (@QuarkusMain)
│   │   ├── domain/          # Entidades imutaveis (@Value @Builder Lombok), Enums e Excecoes puras
│   │   ├── application/     # Casos de Uso e interfaces de saida (application.gateway)
│   │   ├── infrastructure/  # Repositorio Oracle (Panache + SQL externalizado), Client XML, Filtros, Micrometer
│   │   └── presentation/    # Recursos REST (/api/v1), Anotacoes OpenAPI/Swagger, DTOs e RFC 7807
│   └── resources/
│       ├── sql/             # Consultas SQL nativas externalizadas com bind parameters (:param)
│       └── db/migration/    # Migrations Flyway Oracle
└── CLAUDE.md            # Constituicao arquitetural lida automaticamente pelo Claude Code
```

---

## Como Executar Localmente

### 1. Subir Dependencias (Oracle 23ai Free + WireMock Legado XML + Prometheus)
```bash
docker compose -f docker/docker-compose.yml up -d
```

### 2. Iniciar a Aplicacao Quarkus
Via Maven Dev Mode:
```bash
mvn quarkus:dev
```
Ou executando diretamente o metodo `main` da classe `com.charlespaiva.gateway.BankingGatewayApplication` na sua IDE.

### 3. Acessar Documentacao e Observabilidade
- **Swagger UI:** http://localhost:8080/q/swagger-ui
- **OpenAPI Spec:** http://localhost:8080/q/openapi
- **Health Checks:** http://localhost:8080/q/health
- **Metricas Prometheus:** http://localhost:8080/q/metrics

---

## Testes Automatizados e Fluxo SDD com Claude Code

### Testes Unitarios, ArchUnit e Integracao (Testcontainers Oracle + WireMock)
```bash
mvn clean test
```

### Testes de Contrato Postman via CLI (Newman)
```bash
npx newman run postman/Banking_Gateway.postman_collection.json -e postman/Local_Quarkus.postman_environment.json
```

### Comandos no Claude Code
- `/verify-sdd` — Audita aderencia entre `specs/`, codigo-fonte, diagramas e `mvn clean test`.
- `/implement-feature <descricao>` — Evolui contratos em `specs/`, implementa nas 4 camadas, atualiza Postman/diagramas e valida testes.
