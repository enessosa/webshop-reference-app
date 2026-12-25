# ADR 0002 – Quarkus variant of the modular monolith

- **Status:** accepted
- **Date:** 2026-12-06

## Context

Study 01 compares Spring Boot and Quarkus (V1–V4). The Quarkus variant must behave like the Spring
variant, so that measured differences come from the framework and runtime, not from the application.
Quarkus has no counterpart to Spring Modulith.

## Decision

1. **Same domain, same contract, same schema.** `apps/quarkus-modulith` uses the domain modules unchanged,
   implements `api/openapi.yaml`, and runs the Flyway migrations in `db/migration`, which both apps share.
   Its JSON bodies, including the problem responses, are byte-identical to the Spring variant's
   (checked request by request; status line and some framework headers differ).
2. **No Spring parent.** The module has its own pom with the Quarkus BOM; the root pom only aggregates it.
   Otherwise Spring Boot's dependency management would override the Quarkus versions.
3. **Same adapters, same SQL.** Persistence adapters use the `EntityManager` with the queries Spring Data
   issues in the Spring variant (including its rule for skipping the count query of a page), and the same
   transaction boundaries (`@Transactional` per repository call, `QuarkusTransaction` for `Transactions`
   and for `reserve`/`release`). The JPA entities are copies of the Spring variant's.
4. **Own Event Publication Registry** (`de.enes.webshop.events`): stores events in the table of Spring
   Modulith within the publishing transaction, delivers them after the commit on 8 threads in a new
   transaction, deletes them on completion and republishes leftovers at startup. Listener ids have the
   format of Spring Modulith.
5. **Module rules with ArchUnit** (`ModuleBoundariesTest`): the same rules as `ApplicationModules.verify()`
   with `LayeredModuleDetection`, and no cycles between modules.
6. **Same metrics.** Micrometer bridged to OpenTelemetry; both variants export time in seconds, so the
   Grafana dashboard queries the same names. Pool metrics differ by library (`hikaricp_*` / `agroal_*`);
   the dashboard reads both. Both variants record `webshop.ready.time` (process start until the HTTP
   server accepts requests) and log `READY variant=… ready_ms=…`; cold starts are measured by k6 anyway.

## Consequences

- Framework differences that remain on purpose: Tomcat vs Vert.x/Quarkus REST, eager (Spring) vs
  build-time/lazy bean creation (Quarkus; beans that check configuration use `@Startup`), HikariCP vs Agroal,
  Hibernate 7.4 vs 8.0 as managed by each platform.
- The registry is application code here, so it needs its own tests (`EventPublicationRegistryTest`).
- Resource methods are `public` (JAX-RS requirement); path and query parameters are read as strings so
  that malformed values give 400 as in the contract, not the 404 of JAX-RS.
