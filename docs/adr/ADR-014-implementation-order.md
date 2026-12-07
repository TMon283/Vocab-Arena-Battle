---
type: adr
id: ADR-014
status: Accepted
date: 2026-12-06
source: repo/docs/adr/ADR-014-implementation-order.md
---

# ADR-014 — Build the pure battle domain (M2) before the vocabulary system (M3)

## Context
SAD §16 orders vocabulary/solo practice (Phase 2) before the battle vertical slice (Phase 4). The battle rules carry the highest correctness risk (answer-vs-timeout races, streak/Ultimate, stun, completion time, tie-break) and need neither a database nor a UI.

## Decision (owner, 2026-12-06)
M2 — Core Battle Logic & Tests — comes before M3 — Vocabulary System. M2 requirements:
- Pure battle domain, independent of the database, WebSocket and Spring.
- Mock question data (15 questions × 4 options, one correct).
- Unit tests are written **before** the logic (TDD).
- Coverage: scoring, correct streak, Ultimate replacing Basic, wrong answer, timeout, 3 s stun, completion time ([[ADR-012-completion-time-end-point|ADR-012]]), tie-break, draw and match result, plus idempotency and answer-vs-timeout races.
- Once M2 is stable, M3 feeds real vocabulary into the battle engine through a question-provider interface.

## Consequences
- M2 needs only the minimal Gradle backend skeleton (M1a), not PostgreSQL or the frontend.
- The time source must be injectable (`java.time.Clock`) so that tests are deterministic.
- [[ADR-010-question-timer-start|ADR-010]] (timer start) must be approved before the timer/timeout tasks in M2.
