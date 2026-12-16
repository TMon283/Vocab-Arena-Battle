# ADR-MOB-005: 2v2 team assignment, tie-break and attack target

- **Status:** Accepted
- **Date:** 2026-12-10
- **Decider:** Hoàng Thái Minh (owner)

## Decision

- Team assignment: the host assigns players to Team A / Team B in the lobby; the server enforces exactly two per team; assignment is immutable after match start.
- Tie-break: `teamCompletionTimeMs = max(member1.completionTimeMs, member2.completionTimeMs)`; lower wins; exactly equal → DRAW.
- Attack target: deterministic round-robin between the two opposing players, derived from the attacking team's authoritative attack sequence; presentation only.

## Consequences

Target never affects score, timer, stun or result.

## Related QA cases

B2-012, B2-013, B2-015, ROOM-015
