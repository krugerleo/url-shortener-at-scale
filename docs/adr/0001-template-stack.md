# ADR 0001 — Stack do template

**Status:** aceita
**Data:** 2026-12-14

## Contexto

Cinco repositórios de portfólio precisam da mesma base: Java, banco relacional, cache,
migrations, métricas, testes de integração, carga e um harness de avaliação. Sem base
comum, cada projeto começa com versões diferentes e resultados não comparáveis.

## Decisão

- Java 21 e Spring Boot 4.1.2, fixados no `pom.xml`.
- Maven Wrapper 3.9.9 versionado; sem dependência de Maven global.
- PostgreSQL 18 e Redis 8 em imagens fixas, com healthcheck.
- Flyway para schema; `ddl-auto: validate`.
- Testcontainers 2.x nos testes; H2 proibido.
- k6 via imagem fixa; resultado versionado em `benchmarks/`.
- Eval em Java, no classpath de teste, executado por `exec-maven-plugin`.
- GitHub Actions para CI; gitleaks como gate de segredo.

## Alternativas consideradas

- **Gradle:** válido, mas o ecossistema do portfólio já é Maven.
- **Eval em Python:** Ragas/DeepEval de graça, porém adiciona um segundo toolchain ao CI.
- **H2 nos testes:** rápido, mas esconde diferenças de SQL e locking do Postgres.
- **Fork para novos projetos:** carrega histórico e badge; “Use this template” é melhor.

## Consequências

- Positivas: um comando sobe tudo; resultados comparáveis; menos tempo perdido por POC.
- Negativas: atualizar o template exige PR manual em cada projeto; bench em notebook varia.
- Regra: nenhuma imagem ou dependência usa `latest`.
