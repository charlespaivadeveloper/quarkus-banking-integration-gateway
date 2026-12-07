workspace "Quarkus Banking Integration Gateway" "Arquitetura C4 (Context, Container, Component e Dynamic) do Gateway de Integracao Financeira" {

    !identifiers hierarchical

    model {
        # Atores
        coreBankingOperator = person "Sistema Core Bancario" "Sistema consumidor moderno que submete ordens de liquidacao financeira via REST/JSON." "ExternalSystem"
        reconciliationAnalyst = person "Analista de Conciliacao / Ops" "Consulta divergencias contabeis diarias e acompanha metricas de estabilidade das integracoes."

        # Sistemas Externos
        legacyClearingSystem = softwareSystem "Sistema Legado de Compensacao (Clearing)" "Plataforma legada de liquidacao interbancaria que opera exclusivamente via XML ISO 20022 (pacs.008)." "ExternalSystem"
        prometheusMonitoring = softwareSystem "Prometheus / Observabilidade" "Coleta metricas de latencia, vazao por status e hits de idempotencia." "ExternalSystem"

        # Sistema Principal
        bankingGateway = softwareSystem "Banking Integration Gateway" "Gateway corporativo em Java 21 + Quarkus 3.17 para orquestracao de liquidacoes (JSON <-> XML ISO 20022), idempotencia e conciliacao contabil em Oracle." {

            apiContainer = container "Quarkus Integration API" "Servico REST reativo em Java 21 + Quarkus 3.17 estruturado em Clean Architecture (4 camadas)." "Java 21, Quarkus 3.17, JAX-RS, Jackson XML, Lombok" {

                # Camada 4: Presentation
                settlementResource = component "SettlementResource" "Expoe endpoints versionados /api/v1/settlements e /api/v1/reconciliation/divergences com documentacao OpenAPI/Swagger." "JAX-RS Resource (Presentation)"
                problemDetailsMapper = component "GlobalProblemDetailsMapper" "Converte excecoes de validacao (400), negocio (422), nao encontrado (404) e falhas internas (500) para RFC 7807." "JAX-RS ExceptionMapper (Presentation)"

                # Camada 3: Infrastructure (Cross-cutting & Adapters)
                correlationFilter = component "CorrelationIdFilter" "Gera ou propaga X-Correlation-Id nos headers HTTP e injeta correlationId no MDC dos logs JSON." "Container Filter (Infrastructure)"
                apiKeyFilter = component "ApiKeySecurityFilter" "Valida autenticacao via header X-API-Key nas rotas /api/* retornando HTTP 401 RFC 7807 em caso de falha." "Security Filter (Infrastructure)"
                xmlClearingAdapter = component "XmlLegacyClearingAdapter" "Traduz SettlementTransaction para XML ISO 20022 (pacs.008), envia via RestClient e interpreta ClearingResponse XML." "Integration Adapter (Infrastructure)"
                oracleRepository = component "OracleSettlementRepository" "Persiste transacoes com Panache/JPA e executa SQL nativo externalizado (CTE + FULL OUTER JOIN) para conciliacao." "Persistence Adapter (Infrastructure)"
                metricsRecorder = component "MicrometerGatewayMetricsRecorder" "Registra contadores e histogramas de latencia no Micrometer/Prometheus." "Observability Adapter (Infrastructure)"
                clearingHealthCheck = component "LegacyClearingHealthCheck" "Verifica disponibilidade do endpoint legado XML para probes Readiness (/q/health/ready)." "MicroProfile HealthCheck (Infrastructure)"

                # Camada 2: Application
                processSettlementUseCase = component "ProcessSettlementUseCase" "Orquestra trava de idempotencia, validacao de regras bancarias, despacho ao legado XML e persistencia final." "Application Use Case (Application)"
                querySettlementUseCase = component "QuerySettlementUseCase" "Executa consultas de auditoria por UUID e busca divergencias de conciliacao com limite seguro." "Application Use Case (Application)"

                # Camada 1: Domain
                domainModel = component "Domain Model & Rules" "Entidades imutaveis (@Value @Builder): SettlementTransaction, BankAccount, ReconciliationDivergence, SettlementStatus e DomainBusinessException." "Pure Java Domain (Domain)"
            }

            oracleDatabase = container "Oracle Database 23ai" "Armazena transacoes de liquidacao (TB_SETTLEMENT_TRANSACTION com payloads XML em CLOB) e ledger esperado (TB_CLEARING_EXPECTED_LEDGER)." "Oracle Database 23ai Free / Flyway" "Database"
        }

        # Relacionamentos - Nivel 1 (Contexto)
        coreBankingOperator -> bankingGateway "Envia ordens de liquidacao (POST /api/v1/settlements) e consulta status (JSON/HTTPS)" "REST/JSON"
        reconciliationAnalyst -> bankingGateway "Consulta divergencias contabeis diarias e Swagger UI" "REST/JSON"
        bankingGateway -> legacyClearingSystem "Despacha instrucoes de credito ISO 20022 (pacs.008) e recebe protocolo" "REST/XML"
        prometheusMonitoring -> bankingGateway "Coleta metricas operacionais (/q/metrics)" "HTTP/OpenMetrics"

        # Relacionamentos - Nivel 2 (Containers)
        coreBankingOperator -> bankingGateway.apiContainer "Consome API v1 com X-API-Key e Idempotency-Key" "HTTPS/JSON"
        reconciliationAnalyst -> bankingGateway.apiContainer "Consulta /api/v1/reconciliation/divergences" "HTTPS/JSON"
        bankingGateway.apiContainer -> bankingGateway.oracleDatabase "Persiste auditoria, payloads CLOB e consulta divergencias via CTE" "Oracle JDBC Thin"
        bankingGateway.apiContainer -> legacyClearingSystem "Envia Document XML ISO 20022" "HTTP POST (application/xml)"
        prometheusMonitoring -> bankingGateway.apiContainer "Scrape em /q/metrics" "HTTP GET"

        # Relacionamentos - Nivel 3 (Componentes - Clean Architecture)
        coreBankingOperator -> bankingGateway.apiContainer.correlationFilter "1. Requisicao HTTP POST /api/v1/settlements"
        reconciliationAnalyst -> bankingGateway.apiContainer.correlationFilter "Requisicao HTTP GET /api/v1/reconciliation/divergences"

        bankingGateway.apiContainer.correlationFilter -> bankingGateway.apiContainer.apiKeyFilter "2. Propaga X-Correlation-Id no MDC"
        bankingGateway.apiContainer.apiKeyFilter -> bankingGateway.apiContainer.settlementResource "3. Autentica X-API-Key e encaminha ao Resource"
        bankingGateway.apiContainer.settlementResource -> bankingGateway.apiContainer.problemDetailsMapper "Mapeia erros para RFC 7807"

        bankingGateway.apiContainer.settlementResource -> bankingGateway.apiContainer.processSettlementUseCase "4. Invoca execute(ProcessSettlementCommand)"
        bankingGateway.apiContainer.settlementResource -> bankingGateway.apiContainer.querySettlementUseCase "Invoca findById / findDivergences"

        bankingGateway.apiContainer.processSettlementUseCase -> bankingGateway.apiContainer.domainModel "5. Instancia e valida entidades via Builders"
        bankingGateway.apiContainer.processSettlementUseCase -> bankingGateway.apiContainer.oracleRepository "6. Verifica Idempotency-Key e salva estados (SENT_TO_CLEARING -> SETTLED/REJECTED)"
        bankingGateway.apiContainer.processSettlementUseCase -> bankingGateway.apiContainer.xmlClearingAdapter "7. Submete transacao para compensacao"
        bankingGateway.apiContainer.processSettlementUseCase -> bankingGateway.apiContainer.metricsRecorder "8. Registra latencia e status"

        bankingGateway.apiContainer.querySettlementUseCase -> bankingGateway.apiContainer.oracleRepository "Consulta transacao ou divergencias SQL"
        bankingGateway.apiContainer.querySettlementUseCase -> bankingGateway.apiContainer.domainModel "Retorna modelos imutaveis"

        bankingGateway.apiContainer.oracleRepository -> bankingGateway.oracleDatabase "Executa merge JPA e query nativa sql/find_reconciliation_divergences.sql" "JDBC"
        bankingGateway.apiContainer.xmlClearingAdapter -> legacyClearingSystem "POST /legacy/clearing/iso20022/pacs008" "application/xml"
        bankingGateway.apiContainer.clearingHealthCheck -> legacyClearingSystem "GET /__admin/health" "HTTP"
        prometheusMonitoring -> bankingGateway.apiContainer.metricsRecorder "Coleta metricas Micrometer" "HTTP"
    }

    views {
        systemContext bankingGateway "SystemContext" "Diagrama de Contexto (C1) - Banking Integration Gateway" {
            include *
            autoLayout lr
        }

        container bankingGateway "Containers" "Diagrama de Containers (C2) - Banking Integration Gateway" {
            include *
            autoLayout lr
        }

        component bankingGateway.apiContainer "Components" "Diagrama de Componentes (C3) - Clean Architecture (4 Camadas)" {
            include *
            autoLayout tb
        }

        dynamic bankingGateway.apiContainer "SettlementFlow" "Fluxo Dinamico - Processamento de Liquidacao Financeira (JSON -> XML -> Oracle)" {
            coreBankingOperator -> bankingGateway.apiContainer.correlationFilter "POST /api/v1/settlements (JSON + Idempotency-Key)"
            bankingGateway.apiContainer.correlationFilter -> bankingGateway.apiContainer.apiKeyFilter "Injeta X-Correlation-Id no MDC"
            bankingGateway.apiContainer.apiKeyFilter -> bankingGateway.apiContainer.settlementResource "Valida X-API-Key"
            bankingGateway.apiContainer.settlementResource -> bankingGateway.apiContainer.processSettlementUseCase "execute(command)"
            bankingGateway.apiContainer.processSettlementUseCase -> bankingGateway.apiContainer.oracleRepository "findByIdempotencyKey() / save(SENT_TO_CLEARING)"
            bankingGateway.apiContainer.processSettlementUseCase -> bankingGateway.apiContainer.xmlClearingAdapter "submitToClearing(tx)"
            bankingGateway.apiContainer.xmlClearingAdapter -> legacyClearingSystem "POST /legacy/clearing/iso20022/pacs008 (XML)"
            bankingGateway.apiContainer.processSettlementUseCase -> bankingGateway.apiContainer.oracleRepository "save(SETTLED / REJECTED + XML CLOBs)"
            bankingGateway.apiContainer.processSettlementUseCase -> bankingGateway.apiContainer.metricsRecorder "recordSettlementOutcome()"
            autoLayout lr
        }

        styles {
            element "Person" {
                shape Person
                background #08427b
                color #ffffff
            }
            element "Software System" {
                background #1168bd
                color #ffffff
            }
            element "ExternalSystem" {
                background #686868
                color #ffffff
            }
            element "Container" {
                background #438dd5
                color #ffffff
            }
            element "Database" {
                shape Cylinder
                background #2e6295
                color #ffffff
            }
            element "Component" {
                background #85bbf0
                color #000000
            }
        }
    }
}
