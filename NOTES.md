# NOTES

Registro curto de hipótese → baseline → mudança → resultado → decisão. Um bloco por
experimento; números sempre com link para a pasta em `benchmarks/`.

## 2026-12-14 — Baseline do smoke e setup do template

**Hipótese:** o endpoint mínimo deve responder sob carga moderada, mantendo p95 abaixo
de 200 ms e taxa de falha abaixo de 1%.

**Baseline:** primeira medição do smoke em clone limpo; caches locais de Docker e Maven
já estavam aquecidos. Tempo do clone à conclusão do primeiro benchmark: 7 min 41 s.

**Mudança:** criação do cenário k6 e do fluxo `make bench` (commit `9b78e5d`).

**Resultado:** 220.996 requests; p95 1,962 ms; taxa de falha 0,0434%; checks 99,9566%.
Os thresholds passaram. O resultado detalhado está em
[`benchmarks/smoke/20261214T164513Z-9b78e5d`](benchmarks/smoke/20261214T164513Z-9b78e5d).

**Decisão:** manter o smoke como baseline operacional. A medição local é evidência de
regressão, não um SLA; repetir em outra máquina e comparar os metadados antes de concluir.

**Links:** benchmark, PR, issue, dashboard.

## 2026-12-14 — Gate final `make ci`

**Hipótese:** build, testes, avaliação offline e benchmark passam em conjunto no commit
final da POC.

**Baseline:** limites do smoke: p95 abaixo de 200 ms e falhas abaixo de 1%.

**Mudança:** execução completa de `make ci` no commit `1e2a111`.

**Resultado:** 2 testes Maven passaram; eval aprovou 3/3 casos; benchmark teve 276.379
requests, p95 de 1,850 ms, taxa de falha de 0,0286% e 99,9714% de checks aprovados.
O alvo terminou com sucesso e nenhum threshold foi violado. Evidência:
[`benchmarks/smoke/20261214T165129Z-1e2a111`](benchmarks/smoke/20261214T165129Z-1e2a111).

**Decisão:** gate local concluído. A carga é apenas smoke e não substitui teste de
capacidade em ambiente controlado.

**Links:** benchmark, PR, issue, dashboard.
