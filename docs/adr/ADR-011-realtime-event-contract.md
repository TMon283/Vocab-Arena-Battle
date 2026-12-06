---
type: adr
id: ADR-011
status: Proposed
date: 2026-12-06
source: repo/docs/adr/ADR-011-realtime-event-contract.md
---

# ADR-011 — Unified realtime event contract

## Context
Two documents define WebSocket payloads differently:
- SAD §10.4: envelope `{eventId, eventType, matchId, sequence, serverTimestamp (ISO-8601), payload}`.
- Character GDD v1.0 §10.3: flat payloads with `battleId`, `playerId`, `serverTimestamp` as epoch ms, no `sequence`.

The command name also differs: `BATTLE_ANSWER_SUBMIT` (SAD) vs `ANSWER_SUBMITTED` (GDD Battle §8.3). The GDD allows renaming events as long as their meaning is kept.

## Recommendation
- Use the SAD envelope plus a `version` field.
- Use `matchId` (not `battleId`).
- Use ISO-8601 UTC timestamps in the envelope; durations stay in milliseconds (`stunDurationMs`, `deadline` as ISO).
- Character GDD fields (`playerId`, `characterId`, `skillId`, `animationKey`, `vfxKey`, `sfxKey`, `questionNumber`, `comboThreshold`) go inside `payload`.
- The client→server answer command is `BATTLE_ANSWER_SUBMIT` and carries a `requestId`.
- Define the schemas once (JSON Schema in `contracts/`) and generate the TypeScript types.

## Consequences
- No GDD rule changes, only naming and shape.
- Needed before M4 (realtime gateway). It does not block M2, because the battle domain emits domain events, not wire messages.

## Status
**Proposed — awaiting owner approval before M4.**
