import http from 'k6/http';
import { check } from 'k6';

export const options = {
  stages: [
    { duration: '30s', target: 10 }, // warmup
    { duration: '1m',  target: 10 }, // medição
    { duration: '10s', target: 0 },  // rampa de saída
  ],
  thresholds: {
    http_req_failed:   ['rate<0.01'],  // menos de 1% de erro
    http_req_duration: ['p(95)<200'],  // p95 abaixo de 200 ms
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(50)', 'p(90)', 'p(95)', 'p(99)', 'max'],
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const OUT_DIR = __ENV.OUT_DIR || 'benchmarks/smoke';

export default function () {
  const res = http.get(`${BASE_URL}/api/ping`, {
    tags: { endpoint: 'ping' },
    timeout: '5s', // não deixa uma conexão travada segurar o VU por 60s no fim do teste
  });
  check(res, {
    'status 200': (r) => r.status === 200,
    'corpo com status ok': (r) => r.status === 200 && r.json('status') === 'ok',
  });
}

export function handleSummary(data) {
  const values = (metric) => (metric ? metric.values : null);
  const summary = {
    scenario: 'smoke',
    base_url: BASE_URL,
    generated_at: new Date().toISOString(),
    metrics: {
      http_reqs: values(data.metrics.http_reqs),
      http_req_failed: values(data.metrics.http_req_failed),
      http_req_duration: values(data.metrics.http_req_duration),
      checks: values(data.metrics.checks),
    },
  };

  return {
    [`${OUT_DIR}/summary.json`]: JSON.stringify(summary, null, 2),
    stdout: `resultado salvo em ${OUT_DIR}/summary.json\n`,
  };
}
