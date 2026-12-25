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

4. **Package layout.** Each domain module `X` is split into layers under `de.enes.webshop.X`:
   `model` (business objects, events, business exceptions), `service` (use cases) and
   `port` (repositories and outgoing ports). Other modules may use `model` and `service`;
   `port` is implemented only by the module's own adapters. Framework adapters in a variant live in
   further sub-packages such as `de.enes.webshop.X.web` or `de.enes.webshop.X.persistence`.
   In the Spring modulith, `ApplicationModules.verify()` checks these rules; because the domain must
   not carry Spring annotations, the app declares `model` and `service` as public API with its own
   detection strategy (`LayeredModuleDetection`).
5. **Shared kernel only for `Money`.** `domain/shared-kernel` contains the value type `Money`
   (BigDecimal, always EUR) and nothing else, so that it does not become a back door for coupling.
6. **Transactions are a port, too.** The domain does not use `@Transactional`. Where several steps
   must be atomic, it says so through a port: the order service stores the confirmed order and
   publishes `OrderConfirmed` inside `Transactions.inTransaction(…)`. The modulith implements the
   port with a `TransactionTemplate`, and the Event Publication Registry stores the event in that
   transaction, so a crash cannot leave a confirmed order without its shipment event. Single-step
   transactions (e.g. `reserve`, `release`) are added by the variant's configuration with a proxy.

## Consequences

- The checkout logic is identical in all variants; only adapters change.
- Domain modules must not depend on each other directly; cross-domain needs go through ports.
- More Maven modules to maintain than a single `domain` module.
