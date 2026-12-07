# CLAUDE.md — Regras de Engenharia Deterministica (Quarkus Banking Integration Gateway)

## 1. Principios Arquiteturais Inviolaveis
- **Clean Architecture Estrita (4 Camadas):**
  1. `com.charlespaiva.gateway.domain`: Entidades de dominio imutaveis, Value Objects, Enums e Excecoes de negocio. **PROIBIDO** importar `jakarta.persistence`, `jakarta.ws.rs`, `io.quarkus`, `org.eclipse.microprofile` ou camadas externas.
  2. `com.charlespaiva.gateway.application`: Casos de Uso (`*UseCase`), Commands e interfaces de saida em `application.gateway` (`SettlementRepository`, `LegacyClearingGateway`, `GatewayMetricsRecorder`). **PROIBIDO** usar nomenclatura hexagonal (`in.port`, `out.port`, `InboundPort`, `OutboundPort`).
  3. `com.charlespaiva.gateway.infrastructure`: Adaptadores Oracle (Panache + SQL nativo), REST Clients XML, Filtros de Seguranca/MDC, HealthChecks e Metricas Micrometer.
  4. `com.charlespaiva.gateway.presentation`: Resources JAX-RS (`/api/v1/...`), DTOs `record` com anotacoes OpenAPI/Swagger (`@Schema`) e `ExceptionMapper` RFC 7807.
- **Ponto de Entrada Explicito (`@QuarkusMain`):** Manter `com.charlespaiva.gateway.BankingGatewayApplication` implementando `QuarkusApplication` com `Quarkus.run(...)` e `Quarkus.waitForExit()` como entrypoint oficial da aplicacao.
- **Lombok & Builders Obrigatorios:** Utilizar `@Value @Builder` (ou `@Getter @Builder` em entidades JPA) nos POJOs de dominio, comandos e payloads XML para eliminar construtores publicos, getters e setters manuais. A criacao de instancias deve ocorrer exclusivamente via `.builder()...build()`.
- **Java Streams Obrigatorios:** Proibido o uso de estruturas de repeticao imperativas (`for`, `while`, `do-while`) na manipulacao de colecoes; utilizar sempre Java Streams (`stream().map().filter().toList()`).
- **Externalizacao de SQL & Seguranca contra SQL Injection:** Consultas SQL nativas complexas devem residir em `src/main/resources/sql/*.sql` (nunca em blocos multilinha extensos dentro de classes Java) e utilizar exclusivamente *bind parameters* (`:paramName` via `Query.setParameter`), sendo estritamente proibido interpolar parametros via String Templates ou concatenacao.
- **Idioma & Estilo Java 21:**
  - Codigo-fonte (classes, metodos, variaveis, logs tecnicos) em **Ingles**; mensagens de negocio voltadas ao cliente e documentacao funcional em **Portugues (PT-BR)**.

## 2. Protocolo Spec-Driven Development (SDD)
Antes de escrever ou alterar qualquer codigo Java:
1. Leia integralmente `CLAUDE.md` e os contratos em `specs/`.
2. Nunca invente campos JSON/XML, status HTTP ou colunas Oracle que nao estejam explicitamente declarados em `specs/02-api-openapi-contract.yaml`, `specs/03-xml-iso20022-contract.xsd` e `specs/04-oracle-schema-spec.md`.
3. Toda nova funcionalidade exige atualizacao simultanea de:
   - Especificacao em `specs/`
   - Implementacao nas 4 camadas
   - Testes de guarda arquitetural (`CleanArchitectureGuardrailTest`)
   - Testes de integracao (`@QuarkusTest` + Testcontainers Oracle + WireMock)
   - Collection e assertions em `postman/Banking_Gateway.postman_collection.json`
   - Diagramas arquiteturais (`docs/architecture/workspace.dsl`, `docs/architecture/sequence-diagram.txt` e blocos Mermaid no `README.md`) sempre que houver mudanca de fluxo, endpoint ou integracao externa.

## 3. Comandos Obrigatorios de Verificacao (Definition of Done)
Nenhuma tarefa e considerada concluida enquanto todos os comandos abaixo nao passarem com exit code 0:
- Compilacao e testes (ArchUnit + JUnit 5 + Testcontainers): `mvn clean test`
- Validacao de contrato Postman/Newman (quando ambiente local estiver ativo): `npx newman run postman/Banking_Gateway.postman_collection.json -e postman/Local_Quarkus.postman_environment.json`
