import http from 'k6/http';
import { check } from 'k6';

export const options = {
  stages: [
    { duration: '5s', target: 2 },
    { duration: '20s', target: 2 },
    { duration: '5s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<5000'],
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(50)', 'p(90)', 'p(95)', 'p(99)', 'max'],
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const OUT_DIR = __ENV.OUT_DIR || 'benchmarks/jpa-n-plus-one';

export default function () {
  const res = http.get(`${BASE_URL}/api/v1/urls`, {
    tags: { endpoint: 'url-catalog' },
    timeout: '10s',
  });
  const urls = res.status === 200 ? res.json() : [];
  check(res, {
    'status 200': (r) => r.status === 200,
    'returns the seeded catalog': () => Array.isArray(urls) && urls.length === 100,
  });
}

export function handleSummary(data) {
  const values = (metric) => (metric ? metric.values : null);
  const summary = {
    scenario: 'jpa-n-plus-one',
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
