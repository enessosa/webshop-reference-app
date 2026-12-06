// Smoke test: checks that a variant is up and answers basic requests.
// Run: k6 run load-tests/scenarios/smoke.js  (optional: -e BASE_URL=...)
import http from 'k6/http';
import { check } from 'k6';
import { BASE_URL } from '../lib/config.js';

export const options = {
  vus: 1,
  iterations: 1,
  thresholds: { checks: ['rate==1.0'] },
};

export default function () {
  const res = http.get(`${BASE_URL}/health`);
  check(res, { 'health is 200': (r) => r.status === 200 });
}
