# Scope & Roadmap

## Roadmap

**Stage 1 – modular monolith (current)**
- [ ] Review of the original university project
- [x] OpenAPI specification
- [x] Domain module
- [x] Spring Boot modular monolith with PostgreSQL
- [x] Seed data generator and contract tests
- [x] Docker Compose setup and k6 smoke test
- [x] Measurement prerequisites: k6 scenarios S2/S3/S4/single request, result storage, dashboard, pinned versions, CI
- [x] Quarkus modular monolith (V3), same contract, schema and metrics as the Spring variant
- [x] Native builds (V2 Spring, V4 Quarkus)

**Stage 2 – Phase 1 of the study on native compilation**
- [ ] Review of the native variants, ADR, first CI run with all four variants
- [ ] Optional V5: Spring Boot on the JVM with AOT cache (Project Leyden); decided before the first measurement
- [ ] Local load tests (S2, S3) with all variants, pilot run for the rate of S2
- [ ] Azure Container Apps setup (Terraform), then the measurements of Phase 1

**Stage 3 – microservices**
- [ ] Microservice topology, only after Phase 1: its fastest JVM and native variants decide the framework
- [ ] Kafka for shipment events, tracing per hop

**Later stages:** JWT authentication · fault injection for microservices · k3s + Knative

## Reserved Change Requests

The following features are **deliberately not implemented**. They are used as predefined change requests in the study [Modular Monolith vs. Microservices](https://github.com/enessosa/study-modulith-vs-microservices) and must not be added beforehand:

- Product attribute "brand" (CR1)
- Discount vouchers (CR2)
- Returns with refund and restocking (CR3)

## Not in Scope

- Frontend (all studies measure via the API)
- Real payment provider
- Identity provider / authentication service
- User management, admin UI

## Origin

This application is based on a webshop with distributed services that was originally developed as a university project. It was rebuilt for comparable measurements. The changes and their reasons are documented in [`adr/`](adr/).
