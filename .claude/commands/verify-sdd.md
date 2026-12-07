---
description: Audita conformidade entre codigo-fonte, especificacoes SDD, regras de Clean Architecture, Lombok, Streams, SQL externo, Postman e Diagramas
---

Realize uma auditoria completa de determinismo e conformidade arquitetural:

1. Verifique se todas as rotas, parametros, status codes e schemas de `SettlementResource` e DTOs correspondem 100% a `specs/02-api-openapi-contract.yaml`.
2. Verifique se a serializacao XML em `Iso20022XmlPayloads` e `XmlLegacyClearingAdapter` respeita exatamente os elementos definidos em `specs/03-xml-iso20022-contract.xsd`.
3. Verifique se as migrations Flyway em `src/main/resources/db/migration/` e queries externalizadas em `src/main/resources/sql/` correspondem a `specs/04-oracle-schema-spec.md` e utilizam apenas bind parameters (`:param`).
4. Verifique se existem loops imperativos (`for`/`while`) ou construtores/getters/setters manuais em POJOs que deveriam usar Java Streams e Lombok (`@Value @Builder`).
5. Verifique se `docs/architecture/workspace.dsl`, `docs/architecture/sequence-diagram.txt` e os diagramas Mermaid do `README.md` refletem fielmente os componentes e fluxos implementados.
6. Execute `mvn clean test` e apresente um relatorio objetivo de conformidade.
