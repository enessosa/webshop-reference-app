# API

The API is defined **first** in [`api/openapi.yaml`](../api/openapi.yaml). Every variant must implement this contract and pass the contract tests.

| Endpoint | Purpose |
|----------|---------|
| `GET /products?page=…` | Product list |
| `GET /products/{id}` | Product detail |
| `GET /products/search?q=…` | Product search |
| `POST /orders` | Checkout (order → stock reservation → payment) |
| `GET /orders/{id}` | Order detail |
| `GET /health` | Readiness check |

The current customer is passed via the `X-Customer-Id` header (or a JWT, depending on `AUTH_MODE`).
