import http from 'k6/http';
import { check } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const OWNER_NAME = __ENV.OWNER_NAME || 'bench-owner-0001';
const PAGE = __ENV.PAGE || '0';
const OUT_DIR = __ENV.OUT_DIR || 'benchmarks/postgres-tuning';

export const options = {
  scenarios: {
    owner_listing: {
      executor: 'constant-arrival-rate',
      rate: 50,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 20,
      maxVUs: 100,
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    dropped_iterations: ['count==0'],
    http_req_duration: ['p(95)<5000'],
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(50)', 'p(90)', 'p(95)', 'p(99)', 'max'],
};

export default function () {
  const owner = encodeURIComponent(OWNER_NAME);
  const res = http.get(
    `${BASE_URL}/api/v1/owners/${owner}/urls?page=${PAGE}`,
    {
      tags: { endpoint: 'owner-url-list' },
      timeout: '10s',
    },
  );
  const urls = res.status === 200 ? res.json() : [];
  check(res, {
    'status 200': (response) => response.status === 200,
    'returns one page of 50 URLs': () => Array.isArray(urls) && urls.length === 50,
  });
}

export function handleSummary(data) {
  const values = (metric) => (metric ? metric.values : null);
  const summary = {
    scenario: 'postgres-tuning',
    base_url: BASE_URL,
    owner_name: OWNER_NAME,
    page: Number(PAGE),
    generated_at: new Date().toISOString(),
    metrics: {
      http_reqs: values(data.metrics.http_reqs),
      http_req_failed: values(data.metrics.http_req_failed),
      http_req_duration: values(data.metrics.http_req_duration),
      dropped_iterations: values(data.metrics.dropped_iterations),
      checks: values(data.metrics.checks),
    },
  };

  return {
    [`${OUT_DIR}/summary.json`]: JSON.stringify(summary, null, 2),
    stdout: `result saved to ${OUT_DIR}/summary.json\n`,
  };
}
