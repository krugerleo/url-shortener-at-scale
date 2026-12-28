# Eval harness

Minimal contract, reused by POCs 10, 14, and 15:

- `datasets/*.jsonl`: one case per line, with `id`, `task`, `input`, and `expected`.
- `thresholds.json`: `min_pass_rate`, `max_p95_ms`, and `max_cost_usd`.
- Implementation: `ModelClient` + `EvalRunner` in `src/test/java/.../eval`.
- Output: `eval/results/<timestamp>.json` (ignored by Git, published as a CI artifact).

Run:

    ./scripts/eval.sh

Variables: `EVAL_DATASET`, `EVAL_THRESHOLDS`, `EVAL_OUT`.

To replace the client, implement `ModelClient` and instantiate it in `EvalRunner`. The
dataset and gate remain unchanged.
