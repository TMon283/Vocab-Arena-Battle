---
type: adr
id: ADR-001
status: Accepted
date: 2026-12-06
source: repo/docs/adr/ADR-001-technology-stack.md
---

# ADR-001 — Technology Stack

## Context
SAD §7.1 proposed a stack but required repository discovery first. Discovery on 2026-12-06 (see [[PROJECT_DISCOVERY_REPORT]]) found **no existing application code**, so choosing the stack involves no migration.

## Options
1. Accept the SAD stack as proposed.
2. Choose a different backend (e.g. Node.js) to share TypeScript end-to-end.
3. Add Redis from day one.

## Decision (owner, 2026-12-06)
- Frontend: **Next.js + TypeScript**
- Battle renderer: ~~**Phaser 3** (client-only, embedded in the Next.js app)~~ — **superseded 2026-12-16 by [[ADR-018-web-v2-scope-and-source-of-truth|ADR-018]]**: CSS sprite animation, no Phaser ([[ADR-020-roster-and-art-pipeline|ADR-020]]). The rest of this ADR still stands.
- Backend: **Java Spring Boot**, modular monolith
- Backend build tool: **Gradle Kotlin DSL (`build.gradle.kts`)**
- Database: **PostgreSQL**
- Realtime: **WebSocket**
- Redis: **not included**; add only when the architecture demonstrably needs it (e.g. multiple backend instances), via a new ADR.

## Consequences
- Two languages (TypeScript + Java): API/event contracts must be defined once and shared (see [[ADR-011-realtime-event-contract|ADR-011]]).
- Single backend instance for MVP; in-memory per-match timers are acceptable until scaling requires Redis.
- Vercel can host the frontend only; the backend and PostgreSQL need a separate host (ADR-006, still open).
