---
type: adr
id: ADR-010
status: Accepted
date: 2026-12-06
source: repo/docs/adr/ADR-010-question-timer-start.md
---

# ADR-010 — When the 12-second question timer starts

## Context
GDD Battle v1.0 §3.1 says each player has an independent clock and progresses independently (player A may be on question 8 while B is on question 6). SAD ADR-010 left open whether the timer starts for both players at once or per player.

## Options
1. **Per player:** each question's 12 s deadline starts when the server opens that question for that player (after the previous correct answer, or after the 3 s stun ends).
2. **Shared:** question N opens for both players at the same time.

Option 2 contradicts the GDD's independent progression, so it is listed only for completeness.

## Decision (owner, 2026-12-06)
Option 1 — per player. `deadline = questionOpenedAt(player, n) + 12 000 ms`, using server time only. Question 1 opens for both players at the server battle start time.

## Consequences
- The battle domain tracks `questionOpenedAt` and `deadline` per player.
- The client receives `deadline` and `serverTimestamp` and shows a countdown; the server stays authoritative.

## Status
**Accepted 2026-12-06.**
