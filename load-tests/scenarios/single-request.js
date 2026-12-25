// Cold start (Study 01: S1, S1c, C1–C3): exactly one request; its duration is the end-to-end cold
// start if the app was scaled to zero before. Waiting for zero replicas and the 30 repetitions are
// done outside k6 (see load-tests/README.md), so that k6 only measures.
//
//   load-tests/run.sh single-request -e REQUEST=product     # S1 / C3: GET /products/{id}
//   load-tests/run.sh single-request -e REQUEST=checkout    # S1c / C1 / C2: POST /orders
import { check, fail } from 'k6';
import { Trend } from 'k6/metrics';
import { checkout, getProduct, newIdempotencyKey, randomCustomer } from '../lib/webshop.js';
import { stringEnv } from '../lib/config.js';

const REQUEST = stringEnv('REQUEST', 'product');
const firstResponse = new Trend('first_response', true);

export const options = {
  scenarios: {
    single: { executor: 'per-vu-iterations', vus: 1, iterations: 1, maxDuration: '5m' },
  },
  thresholds: { first_response: ['max>=0'], checks: ['rate>=0'] },
};

export default function () {
  let response;
  if (REQUEST === 'product') {
    response = getProduct(1);
  } else if (REQUEST === 'checkout') {
    response = checkout(randomCustomer(), newIdempotencyKey(), [{ productId: 1, quantity: 1 }]);
  } else {
    fail(`REQUEST must be "product" or "checkout", got "${REQUEST}"`);
  }
  const ok = check(response, { 'first response successful': (r) => r.status === 200 || r.status === 201 });
  firstResponse.add(response.timings.duration, { request: REQUEST, ok: String(ok) });
}
