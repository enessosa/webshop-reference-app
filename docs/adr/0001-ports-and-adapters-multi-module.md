# ADR 0001 – Maven multi-module layout with ports & adapters

- **Status:** accepted
- **Date:** 2026-12-05

## Context

The application exists in several variants (Spring Boot modulith, Quarkus modulith, microservices).
Measured differences between variants must come from the architecture, not from diverging business logic.

## Decision

1. **Business logic once, variants many.** The repository is a Maven multi-module project:
   `domain/*` holds framework-free Java, `apps/*` holds the variants.
2. **One Maven module per business domain** (`domain/product`, `domain/order`, `domain/payment`,
   `domain/transport`). Module boundaries are enforced by the compiler, and each microservice
   later depends only on its own domain module.
3. **Ports & adapters (hexagonal architecture).** A domain that needs another domain defines an
   interface (port) itself, e.g. `order` defines `StockReservationPort` and `PaymentPort`.
   Each variant provides the adapter:

   | Variant | Adapter for `StockReservationPort` |
   |---|---|
   | Modulith | calls the product module in-process |
   | Microservices | calls the product service via HTTP |

4. **Package layout.** Domain module `X` uses the package `de.enes.webshop.X` (the module's public API).
   Framework adapters in a variant live in sub-packages such as `de.enes.webshop.X.web` or
   `de.enes.webshop.X.persistence`. In the Spring modulith, `ApplicationModules.verify()` checks
   that modules only use each other's public API.

## Consequences

- The checkout logic is identical in all variants; only adapters change.
- Domain modules must not depend on each other directly; cross-domain needs go through ports.
- More Maven modules to maintain than a single `domain` module.
