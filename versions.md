# Pinned Versions

Everything that can influence a measurement is pinned here. A study records the commit of this
repository it measured; together with this file, the setup is reproducible.
Updated: 2026-12-26. **Change a version only together with this file**, and never during a study.

## Runtime of the variant `app-spring-modulith`

| Component | Version |
|-----------|---------|
| JRE (container) | Eclipse Temurin 25.0.5.1+2 – `eclipse-temurin:25.0.5.1_2-jre@sha256:9d77fb5aea608a432ba5d27f56955e785b8f7f2f646672f702d1c662d4de556c` |
| JVM options | `-XX:MaxRAMPercentage=75` (deploy/docker/Dockerfile) |
| Spring Boot | 4.2.0 (Spring Framework 7.1.0, Tomcat 11.0.27) |
| Spring Modulith | 2.2.0 |
| Hibernate ORM | 7.4.15.Final |
| HikariCP | 7.1.0 |
| Flyway | 12.11.0 |
| PostgreSQL JDBC | 42.7.14 |
| Jackson | 3.1.8 |
| Micrometer / Micrometer Tracing | 1.18.0 / 1.8.0 |
| OpenTelemetry SDK | 1.68.0 |

## Runtime of the variant `app-quarkus-modulith`

| Component | Version |
|-----------|---------|
| JRE (container) | same as above (Temurin 25.0.5.1+2, `-XX:MaxRAMPercentage=75`), fast-jar layout |
| Quarkus | 4.0.1 (Vert.x 5.2.3, SmallRye Config 4.2.2) |
| Hibernate ORM | 8.0.0.CR2 (as managed by the Quarkus 4.0.1 BOM) |
| Agroal (connection pool) | 3.2.1, `min-size` = `max-size` = `DB_POOL_SIZE` |
| Narayana JTA | 7.3.4.Final |
| Flyway | 13.12.2 |
| PostgreSQL JDBC | 42.7.14 |
| Jackson | 3.1.8 |
| Micrometer / OpenTelemetry SDK | 1.17.2 / 1.67.0 (Micrometer bridged to OpenTelemetry) |
| Event Publication Registry | own implementation (`events/`), 8 listener threads like Spring's task executor |

## Native images `app-spring-modulith-native` (V2) and `app-quarkus-modulith-native` (V4)

Same sources and library versions as the JVM variant of the same framework; only the build differs.

| Component | Version |
|-----------|---------|
| Native compiler (both) | Mandrel 25.0.5.1 (JDK 25.0.5.1+2, as the JRE above) – `quay.io/quarkus/ubi9-quarkus-mandrel-builder-image:jdk-25.0.5.1@sha256:7467abce3f9600687d1da3ddb06d8989cfc417db6db2a410b49d605383ea60ec` |
| Base image (both) | `quay.io/quarkus/ubi9-quarkus-micro-image:2.0@sha256:b1df53dc957177b97d4c423b2019556a41e373bf68236ac5526812641f3538ad` |
| Native Build Tools (Spring) | 1.1.18 (managed by Spring Boot 4.2.0) |
| Compiler memory (both) | `-J-Xmx10g` (`NATIVE_IMAGE_OPTIONS` in deploy/docker/Dockerfile) |
| Garbage collector (both) | Serial GC, the default; the JVM variants also select it with 0.5 CPU / 1 GiB |
| Runtime options (both) | `-XX:MaximumHeapSizePercent=75` (deploy/docker/Dockerfile) |

Different library versions between the variants (Hibernate 7.4 vs 8.0, Flyway 12 vs 13) come from the
framework platforms; each variant uses what its platform manages.

## Infrastructure (deploy/compose/docker-compose.yml)

| Component | Image |
|-----------|-------|
| PostgreSQL | `postgres:18.6@sha256:e3d24f6906d0760bf4da0dae872415391ededefad23fd471c47dc53b0ddf3c42` |
| Telemetry (Grafana, Prometheus, Tempo, Loki, OTel Collector) | `grafana/otel-lgtm:0.42.0@sha256:4985d774edb38c05314eb517b929af7464340d8e025e4aff789d395ca74281f1` |
| Load generator | `grafana/k6:2.4.0@sha256:d41bb79cd8de5a7ad619b53570e3712633e8bff0937010a5c6c57a4747e7a276` (a local k6 must be the same version) |

## Build

| Component | Version |
|-----------|---------|
| Build image | `maven:3.9.12-eclipse-temurin-25@sha256:4f82a03a7d6679281952d628131299b1be88d7030a49c6a2b7d2ba2642e44e3e` |
| Maven | 3.9.12 |
| Java release | 25 (`maven.compiler.release`) |

## Tests

| Component | Version |
|-----------|---------|
| JUnit Jupiter | 6.1.3 |
| AssertJ | 3.27.7 |
| Testcontainers | 2.0.5 (PostgreSQL image `postgres:18.6`) |
| Microcks Testcontainers | 0.5.1 (image `quay.io/microcks/microcks-uber:1.16.0`) |
| Quarkus tests | quarkus-junit 4.0.1, REST Assured 6.3.0, ArchUnit 1.5.1, Dev Services with `postgres:18.6` |

## Settings that are part of the setup

| Setting | Default | Where |
|---------|---------|-------|
| App resources | 0.5 CPU, 1 GiB | `APP_CPUS`, `APP_MEMORY` (deploy/compose/.env) |
| DB connection pool | 10 | `DB_POOL_SIZE` |
| Simulated payment time | 200 ms | `PAYMENT_DELAY_MS` |
| Trace sampling | 1.0 | `OTEL_TRACES_SAMPLER_ARG` |
| Metric export interval | 10 s | `management.otlp.metrics.export.step` / `quarkus.otel.metric.export.interval` |
| Metric time unit | seconds (`…_seconds`) in both variants | `base-time-unit` (Spring), default (Quarkus) |
| Seed data | random seed 42; fingerprint `88caf9f83b097261ec3e9cfe10d5514b588c811ab849fbe77c59356b8dce4235` | seed/…/SeedConfig.DEFAULT |
| User mix | 25 % list, 35 % detail, 15 % search, 10 % own order, 15 % checkout (proposal) | load-tests/lib/workload.js |

## Measurement machine

*To be filled in for the dedicated Linux machine before the first measurement:* CPU model, cores/threads,
RAM, kernel, Docker version, CPU governor and turbo setting, CPU pinning (`.env`), network to the
load generator.
