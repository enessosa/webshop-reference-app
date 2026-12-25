// Thresholds that never fail; they only make k6 show the values per request type and phase in
// its summary. Pass/fail criteria belong to the studies (pre-registered hypotheses), not here.
const REQUESTS = ['GET /products', 'GET /products/{id}', 'GET /products/search', 'POST /orders', 'GET /orders/{id}'];

export function reportPerRequest(scenario) {
  const thresholds = {
    [`http_req_duration{scenario:${scenario}}`]: ['p(95)>=0'],
    [`http_req_failed{scenario:${scenario}}`]: ['rate>=0'],
    [`checks{scenario:${scenario}}`]: ['rate>=0'],
    dropped_iterations: ['count>=0'],
  };
  REQUESTS.forEach((name) => {
    thresholds[`http_req_duration{scenario:${scenario},name:${name}}`] = ['p(95)>=0'];
  });
  return thresholds;
}
