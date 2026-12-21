# lab-template

Template reproduzível para POCs de backend e IA: Java 21, Spring Boot 4, PostgreSQL 18,
Redis 8, Flyway, Testcontainers, k6 e um harness de avaliação offline.

O [guia da POC 0](docs/poc-0-guia.md) explica a arquitetura, cada ferramenta,
os fluxos de execução, as validações e um roteiro prático de aprendizagem.

## Stack

| Item | Versão |
| --- | --- |
| Java | 21 |
| Spring Boot | 4.1.2 |
| PostgreSQL | 18 (`postgres:18-alpine`) |
| Redis | 8 (`redis:8-alpine`) |
| Maven Wrapper | 3.9.9 |
| k6 | `grafana/k6:0.57.0` |

## Quickstart (menos de 10 minutos)

Requisitos: Docker, Git, JDK 21 e `make` (Git Bash/WSL no Windows).

Para iniciar outro projeto, crie-o pelo botão **Use this template** do GitHub — nunca
por **Fork**. Substitua os nomes abaixo pela conta e pelo repositório recém-criado.

    git clone https://github.com/SEU_USUARIO/SEU_REPOSITORIO.git
    cd SEU_REPOSITORIO
    cp .env.example .env   # preencha POSTGRES_PASSWORD; .env não é versionado
    make up
    make seed
    make bench

Tempo medido do clone ao primeiro benchmark nesta máquina: **7 min 41 s** (Windows,
16 CPUs; cache local de Docker/Maven já aquecido). O tempo varia conforme a máquina,
rede e caches disponíveis.

O único passo manual é definir `POSTGRES_PASSWORD` no `.env`. Nenhuma senha é
versionada; o compose falha com mensagem explícita se a variável não existir.

## Comandos

| Comando | O que faz |
| --- | --- |
| `make up` | sobe app + Postgres + Redis e espera o health |
| `make seed` | popula 1000 linhas determinísticas |
| `make bench` | roda o k6 smoke e salva em `benchmarks/` |
| `make eval` | roda o harness offline e aplica thresholds |
| `make verify` | build + testes + Testcontainers |
| `make ci` | verify + eval + bench |
| `make reset` | apaga volumes e recria |
| `make down` | derruba os containers |

## Endpoints

- `GET /api/ping` — usado pelo k6.
- `GET /actuator/health` — healthcheck do compose.
- `GET /actuator/prometheus` — métricas, incluindo `lab_build`.

## Estrutura

    src/        aplicação
    scripts/    seed, bench, eval e wait-for
    bench/k6/   cenários de carga
    eval/       dataset, thresholds e resultados
    docs/adr/   decisões de arquitetura

## Limitações conhecidas

- Benchmarks rodam em notebook; variação de p95 entre execuções fica registrada.
- O profile `docker` mostra detalhes de health; não use assim em produção.
