// Requests of the webshop API (api/openapi.yaml), shared by all scenarios.
import http from 'k6/http';
import { BASE_URL, CUSTOMERS, PRODUCTS } from './config.js';

// generous timeout: a cold start may take long, and k6 should measure it, not abort it
const TIMEOUT = __ENV.HTTP_TIMEOUT || '120s';
const JSON_HEADERS = { 'Content-Type': 'application/json' };

export function randomInt(min, max) {
  return min + Math.floor(Math.random() * (max - min + 1));
}

export function randomCustomer() {
  return `customer-${randomInt(1, CUSTOMERS)}`;
}

export function randomProductId() {
  return randomInt(1, PRODUCTS);
}

// unique per checkout, so that every request is a new order
export function newIdempotencyKey() {
  return `k6-${__VU}-${__ITER}-${Date.now()}-${randomInt(0, 1e9)}`;
}

export function health() {
  return http.get(`${BASE_URL}/health`, { tags: { name: 'GET /health' }, timeout: TIMEOUT });
}

export function listProducts(page = 0) {
  return http.get(`${BASE_URL}/products?page=${page}`, { tags: { name: 'GET /products' }, timeout: TIMEOUT });
}

export function searchProducts(q, page = 0) {
  return http.get(`${BASE_URL}/products/search?q=${encodeURIComponent(q)}&page=${page}`,
    { tags: { name: 'GET /products/search' }, timeout: TIMEOUT });
}

// expected: statuses that count as success (default 2xx/3xx), e.g. [404] for a deliberate miss
export function getProduct(id, expected) {
  return http.get(`${BASE_URL}/products/${id}`, withExpected({ tags: { name: 'GET /products/{id}' }, timeout: TIMEOUT }, expected));
}

export function checkout(customerId, idempotencyKey, items) {
  const body = JSON.stringify({
    items,
    shippingAddress: { name: 'Load Test', street: 'Lothstraße 64', postalCode: '80335', city: 'München', country: 'DE' },
  });
  return http.post(`${BASE_URL}/orders`, body, {
    headers: { ...JSON_HEADERS, 'X-Customer-Id': customerId, 'Idempotency-Key': idempotencyKey },
    tags: { name: 'POST /orders' },
    timeout: TIMEOUT,
  });
}

export function getOrder(id, customerId, expected) {
  return http.get(`${BASE_URL}/orders/${id}`, withExpected({
    headers: { 'X-Customer-Id': customerId },
    tags: { name: 'GET /orders/{id}' },
    timeout: TIMEOUT,
  }, expected));
}

function withExpected(params, expected) {
  return expected ? { ...params, responseCallback: http.expectedStatuses(...expected) } : params;
}
