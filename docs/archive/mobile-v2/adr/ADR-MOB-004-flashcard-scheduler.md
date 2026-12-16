# ADR-MOB-004: Flashcard scheduler: versioned fixed intervals (`interval-v1`)

- **Status:** Accepted
- **Date:** 2026-12-10
- **Decider:** Hoàng Thái Minh (owner)

## Decision

`schedulerVersion = "interval-v1"`. Let `I` = current interval in days (0 for a new or lapsed card).
- Again: next due = reviewedAt + 10 minutes; `I` resets to 0.
- Hard: `I' = max(1, round(I × 1.2))` days.
- Good: `I' = 1` if `I = 0`, else `round(I × 2.5)` days.
- Easy: `I' = 4` if `I = 0`, else `round(I × 3.5)` days.
- Cap: 365 days.
Times are stored as UTC instants; "due today" is evaluated in the device's local time zone, so a time-zone change never rewrites stored due instants.
Two offline reviews of the same card (two devices) are both kept and replayed in `reviewedAt` order.
A future scheduler (e.g. FSRS) gets a new `schedulerVersion`; existing schedules are recomputed only by an explicit, versioned migration.

## Consequences

Multipliers (1.2 / 2.5 / 3.5), first-review values (1d / 4d) and the 365-day cap were filled in by Claude under the approved "Good/Easy multiply" rule; owner may adjust before M3.

## Related QA cases

FLASH-005..FLASH-010, FLASH-019, FLASH-020, FLASH-022
