---
type: adr
id: ADR-003
status: Accepted
date: 2026-12-07
source: repo/docs/adr/ADR-003-disconnect-and-abandonment.md
---

# ADR-003 — Disconnect during a match: the clock keeps running

## Context
SAD §5 and §8 require a policy for disconnects, reconnects and abandonment. A win must not be awarded silently. In the M2 domain each player has a server-side timer ([[ADR-010-question-timer-start|ADR-010]]), and `Match.advanceTime` turns a missed deadline into a timeout (wrong answer, 3 s stun, streak reset), as Battle GDD v1.0 §6 already says.

## Decision (option A)
- A disconnected player's timer **keeps running**. Each question they miss times out under the normal GDD rule. No new rule is added and Battle System v1.0 does not change.
- A player who reconnects while the match is still running gets a snapshot of the current state and continues from their current question. Answers they already gave are never scored twice (`requestId`, unique constraint in M5).
- A match therefore always ends within 15 × (12 s + 3 s) ≈ 4 minutes, and the result is calculated as normal (most correct answers, then shorter completion time, [[ADR-012-completion-time-end-point|ADR-012]]).
- There is **no "leave match" button** in the MVP. Closing the tab counts as a disconnect.
- The result screen shows the score of a player who answered nothing at all, without a separate forfeit status.

## Rejected
- **B: forfeit after 30 s offline.** This needs a new rule and a "won by forfeit" status, and a weak connection could lose a match the player was winning.
- **C: A plus a leave button.** Possible later, if testing shows players get stuck waiting.

## Consequences
- M5: a scheduler calls `advanceTime` for every running match, the gateway sends a snapshot on reconnect, and there are tests for a disconnect during a question and during a stun.

## Status
**Accepted by the owner on 2026-12-07.**
