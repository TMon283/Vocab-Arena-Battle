# ADR-MOB-003: Local storage and guest-to-account migration

- **Status:** Accepted
- **Date:** 2026-12-10
- **Decider:** Hoàng Thái Minh (owner)

## Decision

Drift (SQLite) stores guest profile, cached packs, practice history and flashcard review events. Tokens live in platform secure storage, not SQLite.
Migration uploads immutable events with stable IDs in idempotent batches. Conflict rule: union of events by event ID (never overwrite either side), then recompute flashcard schedules from the merged, `reviewedAt`-ordered history with the current scheduler version. Local data is kept until the server acknowledges the batch.

## Consequences

No last-write-wins on derived state; derived state is always recomputed.

## Related QA cases

MIG-001..MIG-013 (MIG-010 unblocked)
