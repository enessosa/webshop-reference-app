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
- **Framework-integrated observability:** OpenTelemetry via Micrometer (Spring Boot) or the Quarkus extensions. The OpenTelemetry Java agent is **not** used, because it does not work with native images and would slow down JVM startup.

## Repository Structure

Maven multi-module project. Guiding idea: **business logic once, variants many** (see [ADR 0001](adr/0001-ports-and-adapters-multi-module.md)).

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
└── docs/                     # documentation and architecture decision records
```

Later additions: `apps/quarkus-modulith/`, `apps/spring-services/` (microservices), `tools/token-generator/`, `deploy/k8s/` (k3s + Knative), `infra/modules/` (Terraform).
