# ADR 0001 — Template stack

**Status:** accepted
**Date:** 2026-12-14

## Context

Five portfolio repositories need the same foundation: Java, a relational database,
cache, migrations, metrics, integration tests, load testing, and an evaluation harness.
Without a shared foundation, each project starts with different versions and
non-comparable results.

## Decision

- Java 21 and Spring Boot 4.1.2, pinned in `pom.xml`.
- Maven Wrapper 3.9.9 committed; no dependency on a global Maven installation.
- PostgreSQL 18 and Redis 8 with pinned images and health checks.
- Flyway for the schema; `ddl-auto: validate`.
- Testcontainers 2.x in tests; H2 is prohibited.
- k6 via a pinned image; results committed under `benchmarks/`.
- Eval in Java on the test classpath, run by `exec-maven-plugin`.
- GitHub Actions for CI; gitleaks as the secret gate.

## Alternatives considered

- **Gradle:** valid, but the portfolio ecosystem already uses Maven.
- **Eval in Python:** Ragas/DeepEval are free, but add a second toolchain to CI.
- **H2 in tests:** fast, but hides SQL and locking differences from Postgres.
- **Fork for new projects:** carries history and a badge; “Use this template” is better.

## Consequences

- Positive: one command starts everything; results are comparable; less time wasted per POC.
- Negative: updating the template requires a manual PR in each project; laptop benchmarks vary.
- Rule: no image or dependency uses `latest`.
