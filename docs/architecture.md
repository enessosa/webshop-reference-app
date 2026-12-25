# Architecture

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

## Design Principles

These rules exist to keep the studies fair:

- **API first:** the OpenAPI contract is the single source of truth.
- **Framework-independent domain module:** business logic is plain Java. Frameworks only provide wiring, persistence and HTTP.
- **Deterministic seed data:** every run starts with the same data set.
- **Contract tests:** every variant must pass the same test suite before it is measured.
- **Configuration via environment variables:** the same image runs locally and in Azure.
- **Framework-integrated observability:** OpenTelemetry via Micrometer (Spring Boot) or the Quarkus extensions. The OpenTelemetry Java agent is **not** used, because it does not work with native images and would slow down JVM startup. Health checks are excluded from traces and metrics.
- **Pinned versions:** every image is pinned by digest, every library by version ([`versions.md`](../versions.md)).

## Repository Structure

Maven multi-module project. Guiding idea: **business logic once, variants many** (see [ADR 0001](adr/0001-ports-and-adapters-multi-module.md)).

```
├── pom.xml                   # Maven parent, versions managed centrally
├── api/openapi.yaml          # API contract
├── domain/                   # framework-independent business logic, one module per domain
│   ├── shared-kernel/        # only the value type Money
│   ├── product/              # each domain: model/ · service/ · port/
│   ├── order/                # ports: ProductCatalogPort, StockReservationPort, PaymentPort, …
│   ├── payment/
│   └── transport/
├── apps/
│   ├── spring-modulith/      # modular monolith, Spring Boot (V1; V2 = native build)
│   └── quarkus-modulith/     # modular monolith, Quarkus (V3; V4 = native build), own parent: Quarkus BOM
├── db/                       # Flyway migrations and test data, shared by both moduliths
├── seed/                     # deterministic seed data generator (plain Java + JDBC)
├── contract-tests/           # black-box tests against the OpenAPI contract, for every variant (BASE_URL)
├── load-tests/               # k6 scripts shared by all studies
│   ├── lib/                  # shared helpers
│   └── scenarios/            # smoke, S1, S2, C1 …
├── deploy/
│   ├── docker/Dockerfile     # images of the variants and the seed (multi-stage, context = repository root)
│   └── compose/              # docker-compose.yml: PostgreSQL, app, seed, grafana/otel-lgtm, k6 (profile load)
└── docs/                     # documentation and architecture decision records
```

Later additions: `apps/spring-services/` (microservices), `tools/token-generator/`, `deploy/k8s/` (k3s + Knative), `infra/modules/` (Terraform).
