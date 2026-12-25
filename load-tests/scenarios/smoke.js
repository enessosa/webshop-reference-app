// Smoke test: one pass through every endpoint of the contract against seeded data.
// Checks that a variant is up and works before it is measured.
// Run: k6 run load-tests/scenarios/smoke.js  (optional: -e BASE_URL=...)
//  or: docker compose -f deploy/compose/docker-compose.yml --profile load run --rm k6 run /scripts/scenarios/smoke.js
import { check, group } from 'k6';
import {
  checkout, getOrder, getProduct, health, listProducts, newIdempotencyKey, randomCustomer, searchProducts,
} from '../lib/webshop.js';
import { PRODUCTS } from '../lib/config.js';

export const options = {
  vus: 1,
  iterations: 1,
  thresholds: { checks: ['rate==1.0'] },
};

export default function () {
  group('health', () => {
    check(health(), { 'health is 200': (r) => r.status === 200 });
  });

  group('catalogue', () => {
    const list = listProducts(0);
    check(list, {
      'list is 200': (r) => r.status === 200,
      'list has 20 products': (r) => r.json('items').length === 20,
      'list counts the whole seed': (r) => r.json('totalItems') === PRODUCTS,
    });
    check(searchProducts('porcelain'), {
      'search is 200': (r) => r.status === 200,
      'search finds products': (r) => r.json('totalItems') > 0,
    });
    check(getProduct(1), { 'detail is 200': (r) => r.status === 200 });
    check(getProduct(PRODUCTS + 1, [404]), { 'unknown product is 404': (r) => r.status === 404 });
  });

  group('checkout', () => {
    const customer = randomCustomer();
    const key = newIdempotencyKey();
    const items = [{ productId: 1, quantity: 1 }, { productId: 2, quantity: 1 }];

    const created = checkout(customer, key, items);
    check(created, {
      'checkout is 201': (r) => r.status === 201,
      'order is confirmed': (r) => r.json('status') === 'CONFIRMED',
    });
    if (created.status !== 201) {
      return;
    }
    const id = created.json('id');
    check(checkout(customer, key, items), {
      'retry returns the same order': (r) => r.status === 201 && r.json('id') === id,
    });
    check(getOrder(id, customer), { 'order is readable': (r) => r.status === 200 });
    check(getOrder(id, 'someone-else', [404]), { 'order of others is 404': (r) => r.status === 404 });
  });
}
