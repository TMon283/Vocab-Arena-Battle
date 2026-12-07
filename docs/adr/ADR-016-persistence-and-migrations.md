---
type: adr
id: ADR-016
status: Accepted
date: 2026-12-06
source: repo/docs/adr/ADR-016-persistence-and-migrations.md
---

# ADR-016 — Persistence approach and new backend dependencies (M3)

## Context
M3.2–M3.4 need PostgreSQL, schema migrations and a loader for vocabulary. CLAUDE.md requires approval before adding dependencies. The owner's machine has Docker 29.6.1 and no local `psql`.

## Proposal
| Dependency | Why | Cost |
|---|---|---|
| `spring-boot-starter-jdbc` (`JdbcClient`) | Plain SQL access. The data is mostly snapshots and simple tables. | Free, open source |
| `org.postgresql:postgresql` (runtime) | PostgreSQL driver | Free |
| Flyway (`flyway-core` + `flyway-database-postgresql`, or the Spring Boot 4 Flyway starter) | Versioned migrations: `V1__vocabulary.sql`, … | Free |
| Testcontainers PostgreSQL (test only) | Integration tests against a real PostgreSQL in Docker | Free; needs Docker running |

Versions come from the Spring Boot BOM. The exact artifact names are checked against Spring Boot 4.1 when they are added. Local dev database: `infra/docker-compose.yml` with the official `postgres` image, credentials in `.env` (git-ignored), placeholders in `.env.example`.

## Alternatives
- **Spring Data JPA/Hibernate:** less SQL to write, but more hidden behaviour (lazy loading, dirty checking). It is harder for a small team that is learning, and gives little benefit for snapshot-style tables. Can be revisited later.
- **H2 in-memory for tests:** faster, but its SQL differs from PostgreSQL, so tests could pass while production fails.

## Consequences
- The pure domains (`battle.domain`, `question`) stay free of these dependencies.
- Integration tests need Docker Desktop running on the developer machine and in CI.
- Claude's cloud sandbox cannot download these libraries (Maven Central is blocked), so M3.2+ is verified only by `gradlew test` on the owner's machine until that changes.

## Status
**Accepted by the owner on 2026-12-06.**

**As implemented (M3):** `spring-boot-starter-jdbc`, `spring-boot-starter-flyway` (Spring Boot 4 needs this starter, `flyway-core` alone is not auto-configured), `flyway-database-postgresql`, `postgresql`; tests: `spring-boot-testcontainers`, `org.testcontainers:testcontainers-postgresql` (Testcontainers 2.x).

**M3.7 addition:** `spring-boot-starter-webmvc` (the Spring Boot 4 name of the web starter). It is the REST layer already approved in [[ADR-001-technology-stack|ADR-001]] and SAD §11, so no separate ADR was needed.
