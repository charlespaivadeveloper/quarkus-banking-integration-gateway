---
description: Implementa ou evolui funcionalidades seguindo estritamente o fluxo SDD (Spec -> Domain -> Application -> Infrastructure -> Presentation -> Tests -> Postman -> Docs)
---

Execute rigorosamente as etapas abaixo na ordem especificada, sem pular etapas:

1. **Leitura de Contexto e Especificacoes:**
   - Leia `CLAUDE.md` e todos os arquivos em `specs/` (`01-system-requirements.md`, `02-api-openapi-contract.yaml`, `03-xml-iso20022-contract.xsd`, `04-oracle-schema-spec.md`).
   - Se a solicitacao do usuario alterar contratos de API, XML ou banco de dados, atualize PRIMEIRO os arquivos em `specs/` antes de tocar em qualquer arquivo `.java`.

2. **Implementacao em Camadas (Clean Architecture + Lombok + Streams):**
   - **Camada 1 (`domain`):** Implemente entidades imutaveis com `@Value @Builder` (Lombok), enums e excecoes de dominio puras (zero imports de frameworks).
   - **Camada 2 (`application`):** Implemente casos de uso (`*UseCase`), commands com `@Value @Builder` e interfaces em `application.gateway` (nunca use nomes hexagonais `in`/`out`). Utilize Java Streams no lugar de loops imperativos.
   - **Camada 3 (`infrastructure`):** Implemente adaptadores Oracle (Panache + SQL externalizado em `src/main/resources/sql/*.sql` com bind parameters), clientes REST/XML, filtros de observabilidade/seguranca e beans CDI (`UseCaseBeanProducer`).
   - **Camada 4 (`presentation`):** Implemente endpoints JAX-RS (`/api/v1/...`), DTOs `record` com anotacoes completas `@Operation`, `@APIResponses` e `@Schema` para o Swagger UI, e mapeamento de erros RFC 7807.

3. **Atualizacao da Suite Postman e Diagramas:**
   - Atualize `postman/Banking_Gateway.postman_collection.json` incluindo requests e scripts de teste JavaScript (`pm.test(...)`) cobrindo casos de sucesso, erro de contrato (`400`), autenticacao (`401`) e regra de negocio (`422`).
   - Se houver alteracao de fluxo, endpoint ou componente, atualize `docs/architecture/workspace.dsl`, `docs/architecture/sequence-diagram.txt` e os blocos Mermaid no `README.md`.

4. **Verificacao Obrigatoria (Quality Gate):**
   - Execute `mvn clean test` e garanta que `CleanArchitectureGuardrailTest` e `SettlementIntegrationTest` (Testcontainers Oracle + WireMock) passem 100%.
   - Caso algum teste falhe, corrija a causa raiz e execute `mvn clean test` novamente antes de encerrar.
