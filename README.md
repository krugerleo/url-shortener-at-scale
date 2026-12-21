# URL Shortener at Scale

Laboratório incremental de performance para uma API de encurtamento de URLs.
O primeiro capítulo reproduz o problema de N+1 no JPA/Hibernate antes de comparar
estratégias de carregamento.

## POC 3 — baseline de N+1

`GET /api/v1/urls` lista links e inclui o nome do proprietário. A relação
`ShortUrl.owner` é `LAZY`; ao acessar o nome de cada proprietário, o Hibernate pode
executar uma consulta adicional por link.

O teste de integração insere 100 links com 100 proprietários distintos e verifica o
número de statements SQL via Hibernate Statistics. Isso isola o custo de consultas do
seed e deixa o resultado reproduzível em PostgreSQL real via Testcontainers.

| Estratégia | SQL para 100 links | Requests k6 (2 VUs/30 s) | p95 | Falhas |
| --- | ---: | ---: | ---: | ---: |
| Lazy access (baseline) | 101 | 2.493 | 28,69 ms | 0% |
| `EntityGraph(owner)` | 1 | 16.285 | 3,98 ms | 0% |

Nesta execução local, o p95 caiu 86,1%. O dataset é pequeno e os números de latência
são referências do ambiente, não promessas de produção; a contagem SQL é a evidência
direta de que a relação deixou de gerar uma consulta por link. Resultados:
[baseline](benchmarks/jpa-n-plus-one/20261220T234701Z-unknown) e
[EntityGraph](benchmarks/jpa-n-plus-one/20261221T004435Z-unknown).

## Rodar localmente

Requisitos: JDK 21, Docker Desktop com o engine iniciado e GNU Make via Git Bash/WSL.

1. Copie `.env.example` para `.env` e defina `POSTGRES_PASSWORD`.
2. Na raiz do projeto, execute:

   ```bash
   make up
   make seed
   make verify
   make bench-jpa
   ```

`make bench-jpa` roda k6 contra a listagem e salva resultado e metadados em
`benchmarks/jpa-n-plus-one/`. Compare as execuções somente no mesmo hardware, dataset e
cenário. `make verify` inclui o teste que mede as consultas no PostgreSQL.

## Ferramentas do experimento

| Ferramenta | Papel nesta POC |
| --- | --- |
| Spring Data JPA + Hibernate | Mapeiam a relação lazy e executam as consultas observadas. |
| PostgreSQL + Flyway | Fornecem schema e dados reproduzíveis no banco alvo. |
| Hibernate Statistics | Conta os prepared statements gerados pelo ORM. |
| Testcontainers | Executa o teste de integração com PostgreSQL real, sem H2. |
| k6 | Mede latência e erros do endpoint sob carga. |

O próximo passo do experimento é comparar `EntityGraph`, `JOIN FETCH`, batch fetch e
DTO projection, mantendo o mesmo dataset e os mesmos critérios de medição.

## Infraestrutura herdada do template

`GET /api/ping`, Actuator, Redis, Docker Compose, CI e o harness offline continuam como
suporte reutilizável para os próximos capítulos. O `.env` local não deve ser versionado;
nenhuma senha ou credencial deve entrar no repositório.
