# Configuration

All configuration is passed via environment variables, so the same image runs locally and in Azure.

| Variable | Values | Purpose |
|----------|--------|---------|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | – | PostgreSQL connection |
| `DB_POOL_SIZE` | e.g. `10` | Connection pool size (constant across variants) |
| `AUTH_MODE` | `none` \| `zero-trust` | Authentication mode ([Modular Monolith vs. Microservices](https://github.com/enessosa/study-modulith-vs-microservices)) |
| `AUTH_PUBLIC_KEY` | PEM | Static key for JWT validation (no identity provider) |
| `FAULT_PAYMENT` | `off` \| `crash` | Fault injection for the payment domain ([Modular Monolith vs. Microservices](https://github.com/enessosa/study-modulith-vs-microservices)) |
| `PAYMENT_DELAY_MS` | e.g. `200` | Simulated payment processing time |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | URL | Telemetry target |
| `OTEL_TRACES_SAMPLER_ARG` | `0.0`–`1.0` | Trace sampling rate |

## Seed Data

Generated deterministically by the `seed` module; every run starts with the same data set.

| Entity | Count |
|--------|-------|
| Products | 10,000 |
| Customers | 1,000 |
| Historical orders | 50,000 |
