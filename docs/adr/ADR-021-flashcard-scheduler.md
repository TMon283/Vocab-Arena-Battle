---
type: adr
id: ADR-021
status: Accepted
date: 2026-12-16
source: repo/docs/adr/ADR-021-flashcard-scheduler.md
---

# ADR-021 — Flashcards for signed-in players: `interval-v1` scheduler

## Context
[[ADR-018-web-v2-scope-and-source-of-truth|ADR-018]] adds flashcards to the web MVP. The mobile spec had chosen a simple, versioned interval scheduler (ADR-MOB-004) plus offline storage. The web version stores everything on the server, so the offline parts no longer apply.

## Decision (owner, 2026-12-16)
- **Who:** signed-in accounts only. Guests get no flashcards (guest progress storage is after MVP).
- **Deck:** the player picks a **topic**; the cards are the `PUBLISHED` items of that topic in the existing vocabulary store (`vocabulary_items`, [[ADR-005-vocabulary-source|ADR-005]]). A "my wrong words" deck is not in MVP.
- **Scheduler** `schedulerVersion = "interval-v1"`. `I` = current interval in days (0 for a new or lapsed card):
  - **Again:** due = reviewedAt + 10 minutes; `I` = 0.
  - **Hard:** `I' = max(1, round(I × 1.2))` days.
  - **Good:** `I' = 1` if `I = 0`, else `round(I × 2.5)` days.
  - **Easy:** `I' = 4` if `I = 0`, else `round(I × 3.5)` days.
  - Cap 365 days.
- Instants are stored in **UTC**. "Due today" is evaluated in the **browser's time zone**, so a time-zone change never rewrites stored due times.
- The server computes due dates; the client only sends the rating.
- Every review is stored as an event (`reviewedAt`, `rating`, `schedulerVersion`, previous/next due). A future scheduler (e.g. FSRS) gets a new version; existing schedules change only through an explicit, versioned migration.
- Studying a card that is not due does not change its schedule unless the player rates it.
- Dropped from MOB-004: offline reviews and merging two offline devices.

## Rejected
- FSRS now — more parameters and data than an MVP needs.
- Client-side scheduling — the server already owns state; no offline mode.

## Consequences
- Table design and screens are decided in the code plan (migration V5+ adds a card-state table and a review-event table).
- Tests: each rating from `I = 0` and from `I > 0`, the 365-day cap, Again → 10 min, due-today across a time-zone boundary, unpublished item with review history.
- Multipliers 1.2 / 2.5 / 3.5, first steps 1 d / 4 d and the cap were filled in by Claude under the approved "Good/Easy multiply" rule; the owner may adjust them before the code phase.

## Status
**Accepted by the owner on 2026-12-16.**
