---
type: adr
id: ADR-019
status: Accepted
date: 2026-12-16
source: repo/docs/adr/ADR-019-2v2-battle.md
---

# ADR-019 — 2v2 private team battle

## Context
[[ADR-018-web-v2-scope-and-source-of-truth|ADR-018]] puts 2v2 in the web MVP. The rules were decided for the mobile spec (ADR-MOB-005, 006, 011, 015, archived in `docs/archive/mobile-v2/adr/`). This ADR carries them over unchanged and fits them to what the repository already does for 1v1.

## Decision (owner, 2026-12-16)
**Questions and scoring (from MOB-006)**
- 4 players, 2 teams of 2. All four get the **same 20 questions** (each in their own order, [[ADR-022-per-player-question-order|ADR-022]]), and **each player answers all 20 independently**: 80 answer opportunities, team score = sum of both members' correct answers, **maximum 40**. Teammates never split a set.
- 1v1 stays at 15 questions. Everything else is the 1v1 rule set: 4 options, 12 s fixed per question, +1 per correct answer, wrong/timeout = 0 + streak reset + 3 s stun **for that player only**, each player has their own streak and Ultimate.

**Teams, tie-break, target (from MOB-005)**
- The **host assigns** players to Team A / Team B in the lobby; the server enforces exactly 2 per team; assignment is frozen at match start.
- Higher team score wins. If equal: `teamCompletionTimeMs = max(member1.completionTimeMs, member2.completionTimeMs)`, lower wins. If that is also equal: **draw**. Each member's `completionTimeMs` follows [[ADR-012-completion-time-end-point|ADR-012]] (stops at question 20).
- Attack target: deterministic round-robin between the two opponents, derived from the attacking team's attack sequence. **Presentation only**: it never changes score, timer, stun or result, and never locks the target's input.

**Disconnect and host (MOB-011 overlaps the repository's ADRs — no second rule)**
- Disconnect during a 2v2 match uses exactly the 1v1 policy of [[ADR-003-disconnect-and-abandonment|ADR-003]]: the clock keeps running, missed questions time out, no forfeit, no leave button. Worst case ≈ 20 × (12 + 3) s = 5 min.
- Host leaving before the match: [[ADR-004-room-lifecycle|ADR-004]] host transfer (to the earliest-joined remaining member); room cancelled if nobody is left. The host has no power over scoring.

**Question selection (MOB-015 not carried over separately)**
- 2v2 reuses the existing 1v1 question-selection code; only the count changes 15 → 20. 1v1 is unchanged.

## Rejected
- 20 questions for the whole team (10 each) — breaks the "everyone does the full set" rule.
- Sum or average of completion times as tie-break — `max` matches "the team is done when its slower member is done".
- Auto-balance teams in join order — friends want to choose their team.

## Consequences
- The battle domain is 1v1 only today; it must support N players grouped in teams (heaviest MVP task). Tests: team totals 40–0, 21–19, 20–20 tie-break, exact draw, four players at different speeds, one teammate done while the other is on 12/20, reconnect restoring all four tracks without double scoring.
- Room capacity becomes 2 or 4 by mode; lobby gets team slots. `ROOM_API.md` / `BATTLE_API.md` change at code time; the `side` (YOU/OPPONENT) field must be extended to player + team (keep the [[ADR-011-realtime-event-contract|ADR-011]] envelope).
- DB: a migration (V5+) adds the mode to rooms/matches and a team to `match_players`.

## Status
**Accepted by the owner on 2026-12-16.**
