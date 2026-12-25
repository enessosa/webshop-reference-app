// What a user of the webshop does – the same for every study and variant.
// One call of userAction() = one HTTP request, so an arrival rate in iterations/s equals requests/s.
//
// Mix (Study 01, S2): 85 % reads, 15 % checkouts. The split of the reads is a proposal and must be
// fixed before the pre-registration; it is recorded in every result (meta.json).
import { check } from 'k6';
import {
  checkout, getOrder, getProduct, listProducts, newIdempotencyKey, randomCustomer, randomInt, randomProductId,
  searchProducts,
} from './webshop.js';
import { PAGE_SIZE, PRODUCTS, SEARCH_TERMS } from './config.js';

export const MIX = {
  listProducts: 0.25,
  getProduct: 0.35,
  searchProducts: 0.15,
  getOrder: 0.10,
  checkout: 0.15,
};

const LAST_PAGE = Math.ceil(PRODUCTS / PAGE_SIZE) - 1;
// orders this VU has created; GET /orders/{id} reads one of them (only the owner may read it)
const ownOrders = [];
const MAX_OWN_ORDERS = 100;

const ACTIONS = {
  listProducts() {
    // early pages are visited more often, as in a real shop
    const page = Math.random() < 0.7 ? randomInt(0, 4) : randomInt(0, LAST_PAGE);
    check(listProducts(page), { 'list 200': (r) => r.status === 200 });
  },
  getProduct() {
    check(getProduct(randomProductId()), { 'detail 200': (r) => r.status === 200 });
  },
  searchProducts() {
    const term = SEARCH_TERMS[randomInt(0, SEARCH_TERMS.length - 1)];
    check(searchProducts(term, Math.random() < 0.8 ? 0 : randomInt(1, 5)), { 'search 200': (r) => r.status === 200 });
  },
  getOrder() {
    if (ownOrders.length === 0) {
      ACTIONS.getProduct();   // this VU has no order yet; stays a read, so the 85/15 split holds
      return;
    }
    const order = ownOrders[randomInt(0, ownOrders.length - 1)];
    check(getOrder(order.id, order.customer), { 'order 200': (r) => r.status === 200 });
  },
  checkout() {
    const customer = randomCustomer();
    const items = [];
    const products = new Set();
    for (let i = randomInt(1, 3); i > 0; i--) {
      products.add(randomProductId());
    }
    products.forEach((productId) => items.push({ productId, quantity: randomInt(1, 2) }));

    const response = checkout(customer, newIdempotencyKey(), items);
    const ok = check(response, {
      'checkout 201': (r) => r.status === 201,
      'checkout confirmed': (r) => r.status === 201 && r.json('status') === 'CONFIRMED',
    });
    if (ok) {
      ownOrders.push({ id: response.json('id'), customer });
      if (ownOrders.length > MAX_OWN_ORDERS) {
        ownOrders.shift();
      }
    }
  },
};

const CUMULATIVE = (() => {
  let sum = 0;
  return Object.entries(MIX).map(([name, share]) => {
    sum += share;
    return [name, sum];
  });
})();

if (Math.abs(CUMULATIVE[CUMULATIVE.length - 1][1] - 1) > 1e-9) {
  throw new Error('The shares in MIX must add up to 1');
}

export function userAction() {
  const r = Math.random();
  const [name] = CUMULATIVE.find(([, limit]) => r < limit) || CUMULATIVE[CUMULATIVE.length - 1];
  ACTIONS[name]();
}

export function runAction(name) {
  ACTIONS[name]();
}
