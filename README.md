# Webshop Reference Application

> **Status:** 🔨 In development – Stage 1 (modular monolith on Spring Boot and Quarkus, JVM and native)

A small webshop that serves as the **system under test** for a series of architecture studies. It is not a production-ready shop. It is **realistic enough for meaningful measurements** and **identical across all variants**, so that differences in the results come from the architecture being studied, not from the code.

## Studies Using This Application

| Study | What it varies |
|-------|----------------|
| [Java Native Compilation on Serverless Containers](https://github.com/enessosa/study-java-native-serverless) | Framework and runtime (Spring Boot / Quarkus × JVM / native), topology in Phase 2 |
| [Break-even of Scale-to-Zero](https://github.com/enessosa/study-scale-to-zero-breakeven) | Operating model and traffic profile |
| [Modular Monolith vs. Microservices](https://github.com/enessosa/study-modulith-vs-microservices) | Topology, authentication mode, fault injection |

Each study pins the exact version of this application it used (Git tag + container image digest).

## Quick Start

```bash
mvn verify                                              # build + tests (needs Docker)
cp deploy/compose/.env.example deploy/compose/.env      # resources, CPU pinning, variant
docker compose -f deploy/compose/docker-compose.yml up -d --build
load-tests/run.sh smoke
```

## Documentation

| Document | Content |
|----------|---------|
| [Architecture](docs/architecture.md) | Domains, topologies, design principles, repository structure |
| [API](docs/api.md) | Endpoints and OpenAPI contract |
| [Build & run](docs/build-and-run.md) | Compose, contract tests, load tests, Grafana |
| [Configuration](docs/configuration.md) | Environment variables, seed data |
| [Scope & roadmap](docs/roadmap.md) | Roadmap, reserved change requests, out of scope, origin |
| [ADRs](docs/adr/) | Architecture decision records |
