# Webshop Reference Application

> **Status:** 🔨 In development – Stage 1 (modular monolith, Spring Boot, JVM)

A small webshop that serves as the **system under test (SUT)** for a series of architecture studies. It is not meant to be a production-ready shop. Its purpose is to be **realistic enough for meaningful measurements** and **identical across all variants**, so that differences in the results come from the architecture being studied – not from the code.

## Studies Using This Application

| Study | What it varies |
|-------|----------------|
| [Study 01 – Java Native Compilation on Serverless Containers](../study-java-native-serverless) | Framework and runtime (Spring Boot / Quarkus × JVM / native), topology in Phase 2 |
| [Study 02 – Break-even of Scale-to-Zero](../study-scale-to-zero-breakeven) | Operating model and traffic profile |
| [Study 03 – Modular Monolith vs. Microservices](../study-modulith-vs-microservices) | Topology, authentication mode, fault injection |

Each study pins the exact version of this application it used (Git tag + container image digest).

## Business Domains

| Domain | Responsibility |
|--------|----------------|
| **Webshop** | Entry point, aggregates calls (backend for frontend) |
| **Product** | Catalogue, search, stock |
| **Order** | Order creation and status |
| **Payment** | Payment processing – **simulated** with a fixed processing time |
| **Transport** | Shipment handling, triggered asynchronously by an event |

## Topologies

| Topology | Status | Communication between domains |
|----------|--------|-------------------------------|
| Modular monolith | 🔨 in development | In-process calls and application events |
| Microservices | ⏳ planned | Synchronous HTTP; Kafka for the shipment event |

In both topologies, Transport is treated as an external system that receives shipment events via Kafka (from Stage 6 on).

## API

The API is defined **first** in [`api/openapi.yaml`](api/openapi.yaml). Every variant must implement this contract and pass the contract tests.

| Endpoint | Purpose |
|----------|---------|
| `GET /products?page=…` | Product list |
| `GET /products/{id}` | Product detail |
| `GET /products/search?q=…` | Product search |
| `POST /orders` | Checkout (order → stock reservation → payment) |
| `GET /orders/{id}` | Order detail |
| `GET /health` | Readiness check |

The current customer is passed via the `X-Customer-Id` header (or a JWT, depending on `AUTH_MODE`).

## Design Principles

These rules exist to keep the studies fair:

- **API first:** the OpenAPI contract is the single source of truth.
- **Framework-independent domain module:** business logic is plain Java. Frameworks only provide wiring, persistence and HTTP.
- **Deterministic seed data:** every run starts with the same data set.
- **Contract tests:** every variant must pass the same test suite before it is measured.
- **Configuration via environment variables:** the same image runs locally and in Azure.
- **Framework-integrated observability:** OpenTelemetry via Micrometer (Spring Boot) or the Quarkus extensions. The OpenTelemetry Java agent is **not** used, because it does not work with native images and would slow down JVM startup.

## Seed Data

| Entity | Count |
|--------|-------|
| Products | 10,000 |
| Customers | 1,000 |
| Historical orders | 50,000 |

## Configuration

| Variable | Values | Purpose |
|----------|--------|---------|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | – | PostgreSQL connection |
| `DB_POOL_SIZE` | e.g. `10` | Connection pool size (constant across variants) |
| `AUTH_MODE` | `none` \| `zero-trust` | Authentication mode (Study 03) |
| `AUTH_PUBLIC_KEY` | PEM | Static key for JWT validation (no identity provider) |
| `FAULT_PAYMENT` | `off` \| `crash` | Fault injection for the payment domain (Study 03) |
| `PAYMENT_DELAY_MS` | e.g. `200` | Simulated payment processing time |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | URL | Telemetry target |
| `OTEL_TRACES_SAMPLER_ARG` | `0.0`–`1.0` | Trace sampling rate |

## Reserved Change Requests

The following features are **deliberately not implemented**. They are used as predefined change requests in Study 03 and must not be added beforehand:

- Product attribute "brand" (CR1)
- Discount vouchers (CR2)
- Returns with refund and restocking (CR3)

## Not in Scope

- Frontend (all studies measure via the API)
- Real payment provider
- Identity provider / authentication service
- User management, admin UI

## Repository Structure

Maven multi-module project. Guiding idea: **business logic once, variants many** (see [ADR 0001](docs/adr/0001-ports-and-adapters-multi-module.md)).

```
├── pom.xml                   # Maven parent, versions managed centrally
├── api/openapi.yaml          # API contract
├── domain/                   # framework-independent business logic, one module per domain
│   ├── product/
│   ├── order/                # incl. ports: StockReservationPort, PaymentPort
│   ├── payment/
│   └── transport/
├── apps/
│   └── spring-modulith/      # modular monolith, Spring Boot (Stage 1)
├── seed/                     # deterministic seed data generator
├── contract-tests/           # tests against the OpenAPI contract
├── load-tests/               # k6 scripts shared by all studies
│   ├── lib/                  # shared helpers
│   └── scenarios/            # smoke, S1, S2, C1 …
├── deploy/compose/           # docker-compose.yml incl. PostgreSQL and grafana/otel-lgtm
└── docs/adr/                 # architecture decision records
```

Later additions: `apps/quarkus-modulith/`, `apps/spring-services/` (microservices), `tools/token-generator/`, `deploy/k8s/` (k3s + Knative), `infra/modules/` (Terraform).

## Build & Run

```bash
mvn verify                                              # build + tests (incl. Spring Modulith structure check)
docker compose -f deploy/compose/docker-compose.yml up -d
mvn -pl apps/spring-modulith spring-boot:run
k6 run load-tests/scenarios/smoke.js
```

## Roadmap

**Stage 1 – modular monolith (current)**
- [ ] Review of the original university project
- [ ] OpenAPI specification
- [ ] Domain module
- [ ] Spring Boot modular monolith with PostgreSQL
- [ ] Seed data generator and contract tests
- [ ] Docker Compose setup and k6 smoke test

**Later stages:** Quarkus and native variants · Kafka for shipment events · microservice topology · JWT authentication · fault injection

## Origin

This application is based on a webshop with distributed services that was originally developed as a university project. It was rebuilt for comparable measurements. The changes and their reasons are documented in [`docs/adr/`](docs/adr/).