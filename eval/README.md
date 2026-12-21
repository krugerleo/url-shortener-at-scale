# Eval harness

Contrato mínimo, reutilizado pelas POCs 10, 14 e 15:

- `datasets/*.jsonl`: um caso por linha, com `id`, `task`, `input` e `expected`.
- `thresholds.json`: `min_pass_rate`, `max_p95_ms` e `max_cost_usd`.
- Implementação: `ModelClient` + `EvalRunner` em `src/test/java/.../eval`.
- Saída: `eval/results/<timestamp>.json` (ignorado no git, publicado como artefato no CI).

Rodar:

    ./scripts/eval.sh

Variáveis: `EVAL_DATASET`, `EVAL_THRESHOLDS`, `EVAL_OUT`.

Trocar o cliente: implemente `ModelClient` e instancie no `EvalRunner`. O dataset e o gate
não mudam.
