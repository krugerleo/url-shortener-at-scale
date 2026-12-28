# Complete POC 0 Guide — `lab-template`

> POC 0 history: this guide describes the original template. The schema and metric
> mentioned below do not represent this repository's current domain; for POC 3, use
> the README and the `url-shortener-at-scale` code.

## 1. What it is for

`lab-template` is a shared foundation for small backend and AI projects. The POC
demonstrates that someone can clone the repository, configure a local password, start
the application with a database and cache, create the schema, insert data, test,
measure, and evaluate behavior without manually preparing each tool.

It is starter infrastructure, not a complete business application. The `/api/ping`
endpoint is intentionally simple: it lets you validate the API and measure the stack
without mixing results with domain rules. Redis is ready and monitored, but does not
yet implement a business cache. The evaluation harness is also local and deterministic;
it does not call an LLM or represent the quality of a real model.

## 2. Architecture map

```text
Developer
  └─ make up / make seed / make bench / make eval / make verify
       ├─ Docker Compose
       │    ├─ app: Spring Boot / Java 21
       │    │    ├─ GET /api/ping
       │    │    ├─ Actuator: health, info, and Prometheus
       │    │    ├─ Flyway: applies SQL migrations
       │    │    ├─ PostgreSQL: datasource and schema
       │    │    └─ Redis: ready and verified dependency
       │    ├─ postgres:18-alpine
       │    └─ redis:8-alpine
       ├─ k6: HTTP load against /api/ping
       ├─ EvalRunner: JSONL dataset + replaceable client + thresholds
       └─ Maven/Surefire/Testcontainers: local and CI tests
```

The usual flow is:

1. Compose starts Postgres and Redis, waits for their health checks, and only then
   starts the application.
2. At startup, Flyway applies the migrations; Hibernate only validates the schema.
3. The seed runs through an explicit command and inserts one thousand reproducible rows.
4. The application's health check queries Actuator, which aggregates the health of the
   service and its configured dependencies.
5. k6 measures `/api/ping`; the script writes the summary and metadata for that run.
6. Maven runs the tests; Testcontainers starts an isolated real Postgres instance for
   integration testing.
7. The offline harness runs JSONL cases, measures latency/cost, and can fail on
   thresholds.

## 3. Tools: what they do and why they are here

| Tool | What it does in this POC | What to learn by observing it |
| --- | --- | --- |
| Java 21 | Application and test language and runtime. | Compilation, JVM, LTS versions, and environment-based configuration. |
| Spring Boot 4.1.2 | Starts the service, injects dependencies, and integrates web, database, and Actuator. | How starters enable features and profiles separate configuration. |
| Maven Wrapper 3.9.9 | Downloads/selects the Maven version pinned by the project and runs the build lifecycle. | Phases such as `test`, `package`, and `verify`; `verify` includes tests. |
| Surefire | Maven plugin that discovers and runs JUnit tests during `test`. | Reports in `target/surefire-reports` and the difference between a failure and an error. |
| Docker Compose | Creates containers, network, ports, volumes, and stack dependencies. | The difference between a container, image, volume, and health check. |
| PostgreSQL 18 | Relational database used at runtime and in integration tests. | Real SQL, constraints, JSONB, indexes, and persistence through volumes. |
| Redis 8 | Cache service available in Compose and included in health checks. | How the application configures and verifies a cache dependency. |
| Flyway | Applies versioned SQL migrations at startup. | Ordered, immutable schema evolution; future changes receive V2, V3, etc. |
| `scripts/seed.sql` | Populates 1,000 predictable rows when someone runs `make seed`. | A seed is demo data, not a migration, and does not run at startup. |
| Actuator | Exposes operational application endpoints. | Health answers “is it working?”; info provides context; metrics expose measurements. |
| Micrometer + Prometheus registry | Converts application metrics into the format consumed by Prometheus. | `/actuator/prometheus` is a scrape endpoint, not a Prometheus server. |
| Testcontainers | Starts a disposable Postgres instance in Docker for integration testing. | Testing against the real database avoids differences hidden by an in-memory database. |
| k6 0.57.0 | Generates concurrent HTTP traffic and calculates latency/error metrics. | VUs, ramps, checks, thresholds, p95, and benchmark variability. |
| EvalRunner | Runs JSONL inputs through the `ModelClient` interface and applies limits. | Separate the dataset, evaluated implementation, measurement, and pass criteria. |
| GitHub Actions | Automates build/tests, secret scanning, and eval; schedules benchmarks. | Independent jobs, artifacts, PR triggers, and scheduled runs. |
| gitleaks | Searches Git history/diffs for secret patterns in CI. | A scanner helps, but does not replace keeping credentials out of the repository. |
| GNU Make | Provides a short, repeatable interface for common operations. | Each target is a contract that chains already documented commands. |

The Maven Wrapper pins the distribution in `.mvn/wrapper/maven-wrapper.properties`;
dependencies are managed by the Spring Boot parent. In Spring Boot 4, Flyway needs
`spring-boot-starter-flyway` for auto-configuration, as well as
`flyway-database-postgresql` to recognize the database. Adding only `flyway-core` does
not automatically run migrations.

The custom metric is named `lab_build`, has a constant value of `1`, and has `version`
and `commit` labels. This identifies the deployed version without turning version and
commit into numeric metrics. The `_info` suffix is reserved/handled by Micrometer's
Prometheus registry; therefore, the code registers `lab_build` directly, not
`lab_build_info`.

## 4. Files and their responsibilities

- `pom.xml`: versions, dependencies, plugins, and the Maven `eval` profile.
- `mvnw`, `mvnw.cmd`, `.mvn/`: Maven Wrapper.
- `docker-compose.yml`: app, Postgres, Redis, ports, health checks, and named volumes.
- `Dockerfile`: multi-stage build; compiles with JDK 21 and runs on a JRE as a non-root user.
- `.env.example`: local configuration names without a filled-in password; the real `.env`
  is ignored by Git.
- `src/main/java/.../PingController.java`: implementation of `GET /api/ping`.
- `src/main/java/.../MetricsConfig.java`: `lab_build` metric.
- `src/main/resources/application.yml`: common configuration, datasource, Redis,
  Actuator, and Hibernate schema validation.
- `src/main/resources/application-docker.yml`: Docker profile details.
- `src/main/resources/db/migration/V1__baseline.sql`: initial `lab_item` schema.
- `scripts/seed.sql`: idempotent data load, separate from the application lifecycle.
- `bench/k6/smoke.js`: k6 load scenario, checks, and thresholds.
- `scripts/bench.sh`: runs k6 in a container and records results/metadata.
- `benchmarks/<scenario>/<run>/`: evidence for each run; do not overwrite prior results.
- `eval/datasets/`, `eval/thresholds.json`: evaluation cases and pass limits.
- `src/test/java/.../eval/`: `ModelClient` contract, stub, and offline runner.
- `scripts/eval.sh`: compiles test classes and starts the runner.
- `.github/workflows/ci.yml`: verify, gitleaks, and eval on push/PR.
- `.github/workflows/bench.yml`: manual or weekly benchmark and artifact upload.
- `Makefile`: operational `make` interface.
- `docs/adr/0001-template-stack.md`: records decisions and alternatives.
- `NOTES.md`: notebook of hypotheses, measurements, and experimental decisions.

## 5. Configure and run

### Requirements

Install Git, Docker Desktop with its engine running, Java 21, and GNU Make. On Windows,
use Git Bash or WSL. The Makefile selects `sh.exe` on Windows and Bash on Linux/WSL;
scripts are invoked explicitly so they do not depend on how Make's shell launches POSIX
files.

### First use

```bash
git clone URL_OF_CREATED_REPOSITORY
cd REPOSITORY_NAME
cp .env.example .env
```

Set `POSTGRES_PASSWORD` in `.env`; never copy a real password into the README or Git.
Then:

```bash
make help
make up
make seed
make bench
```

`make bench` depends on `up` and `seed`, so it can also be used as a combined workflow.
The first `up` may take longer because it downloads images and dependencies. `make seed`
can be run again: the `code` key is unique, and the SQL updates conflicts to keep the
state deterministic.

### Endpoints

| Endpoint | Use |
| --- | --- |
| `GET /api/ping` | Minimal response used by the test and k6. |
| `GET /actuator/health` | Health of the application and configured dependencies; used as a health check. |
| `GET /actuator/info` | Build information and values configured under `info`. |
| `GET /actuator/prometheus` | Micrometer metrics in Prometheus format, including `lab_build`. |

### Make targets

| Command | Effect |
| --- | --- |
| `make help` | Lists the available targets. |
| `make up` | Builds/starts the stack and waits for the health endpoint. |
| `make seed` | Runs `scripts/seed.sql` with `psql` inside the PostgreSQL container. |
| `make bench` | Runs `up`, `seed`, and the k6 smoke scenario. |
| `make eval` | Runs the offline evaluation and fails if any threshold is violated. |
| `make verify` | Runs `./mvnw -B verify`: build and tests, including Testcontainers. |
| `make ci` | Chains verify, eval, and bench. Use it to run the full path. |
| `make logs` | Follows service logs. |
| `make down` | Stops and removes containers while preserving volumes. |
| `make reset` | Removes containers and volumes and recreates the stack; deletes local database/cache data. |

## 6. How to read the tests and measurements

### Maven tests

`PingControllerTest` validates the basic response format without starting the
application. The integration test initializes Spring Boot and Postgres 18 in
Testcontainers; it verifies that Flyway recorded version 1 and that the migration
created `lab_item`. The test database is isolated and starts without seed data. CI
publishes Surefire reports even when a test fails, to make diagnosis easier.

There is no H2: using the same type of database in tests helps detect SQL incompatibility
before integrating with a real environment.

### k6 load

The scenario uses at most 10 VUs: 30 seconds of warm-up, 60 seconds of measurement, and
10 seconds to ramp down. Each request has a 5-second timeout. The test checks HTTP 200
and `status: ok`; thresholds are `http_req_failed < 1%` and p95 below 200 ms.

The JSON summary contains requests, failure rate, latencies, and checks. `metadata.txt`
stores the scenario, time, commit, branch, URL, k6 image, system, CPUs, and tool versions.
The directory is unique by timestamp/commit: do not edit `summary.json` or compare runs
from different scenarios or machines as if they were equivalent. A laptop is useful for
approximate regression checks, not for promising production capacity.

### Offline evaluation

Each line of `eval/datasets/smoke.jsonl` describes an input and its expected output. The
runner invokes a `ModelClient`; `UppercaseClient` is a deterministic, free stub that
demonstrates the structure. The result records cases, output, latency, and cost. The
process exits with code 1 when pass rate, p95, or cost exceeds `eval/thresholds.json`.

To evaluate a real model, implement `ModelClient` with the appropriate client, review
the dataset/thresholds, and protect credentials with the CI secrets mechanism. Do not
put an API key in the dataset, code, `.env.example`, or public artifacts.

## 7. Continuous integration and protection

On pushes to `main` and pull requests, `ci.yml` runs three jobs:

1. `verify`: configures Java 21, runs Maven `verify`, and publishes Surefire reports.
2. `secrets`: checks out the full history so gitleaks can search for secrets.
3. `eval`: runs the offline dataset and publishes the results.

`bench.yml` can be started manually or runs weekly. A step generates a random password
for Postgres and exports it through `GITHUB_ENV`, which makes it available to subsequent
steps; this way, all `docker compose` commands receive the variable without storing
static credentials in the workflow. Results and logs are published as artifacts.

Image, dependency, and tool versions are declared without the `latest` tag. The database
does not use H2. Local secrets belong in `.env`, which is ignored; in CI, provide them
only through appropriate variables/secrets.

## 8. Important decisions

- **“Use this template,” not fork:** new projects should start from GitHub's template
  option; this avoids inheriting history and the fork relationship. The repository must
  be marked as a template in GitHub settings to show this option.
- **Explicit seed:** SQL runs only with `make seed`; it is not mixed with migrations and
  does not run automatically at every startup.
- **Real Postgres in tests:** Testcontainers prevents H2 from hiding differences from
  the runtime database.
- **Schema managed by Flyway:** Hibernate uses `ddl-auto: validate`, not `update`.
- **Build metric with a constant value:** labels describe the version/commit; value 1
  indicates that this combination is active.
- **Pinned k6 image and preserved evidence:** each result records the version and lives
  in its own directory for comparison.
- **Java harness on the test classpath:** does not add a second production runtime; the
  Maven `eval` profile runs it separately from the application.

## 9. Learn by using the POC

You do not need to study every tool before getting started. Use this cycle:

1. **Short concept:** read the tool's documentation to understand what it solves.
2. **Run it:** execute a target (`make up`, `make verify`, `make bench`) and inspect the
   artifacts/logs it produces.
3. **Experiment safely:** in a branch or disposable copy, change one thing at a time—
   for example, a threshold or a migration—and see which validation detects it. Do not
   run `make reset` on data you want to preserve.
4. **Explain in your own words:** describe why the tool exists, what problem it solves
   here, and what it does not solve.

Suggested order:

1. Docker/Compose: container, port, volume, network, and health check.
2. Maven/Surefire: dependencies, phases, and test reports.
3. Spring Boot/Actuator: configuration, profiles, health, and metrics.
4. SQL/Flyway/seed: versioned migration versus repeatable data loading.
5. Testcontainers: temporary infrastructure for integration testing.
6. k6: VUs, duration, percentiles, checks, and failure limits.
7. Eval: dataset, client, pass rate, latency, cost, and gate.
8. GitHub Actions/gitleaks: automation, artifacts, and secret prevention.

When investigating a failure, first check the report from the tool that detected it:
Surefire in `target/surefire-reports`, evaluation in `eval/results/`, benchmarks in
`benchmarks/`, and logs in `docker compose logs`.

## 10. Evidence, limits, and wrap-up

The development-environment checks for this delivery include build/tests, Testcontainers,
repeatable seed, eval, and benchmark. In the clean clone used for the trial, the first
benchmark completed in 7 min 41 s, with local Docker and Maven caches already warm. The
smoke run recorded 220,996 requests, p95 of 1.962 ms, a failure rate of 0.0434%, and
99.9566% of checks passing. Thresholds passed. The [result and its
metadata](../benchmarks/smoke/20261214T164513Z-9b78e5d) let you inspect the run.
In the final `make ci` run, the 2 tests passed, eval approved 3/3 cases, and the smoke
run recorded 276,379 requests, p95 of 1.850 ms, and 0.0286% failures; see the
[final validation artifact](../benchmarks/smoke/20261214T165129Z-1e2a111).
These values depend on the machine; record specific evidence in `NOTES.md` and do not
treat a local benchmark as a production guarantee.

The POC does not demonstrate high availability, deployment, authentication, authorization,
business caching, horizontal scaling, complete security, or the cost/quality of an LLM.
It also does not turn a local benchmark into an SLA. These are topics for future projects.

The final publishing step is operational: mark the repository as a **Template repository**
on GitHub and, when starting each new project, click **Use this template**—never **Fork**.
