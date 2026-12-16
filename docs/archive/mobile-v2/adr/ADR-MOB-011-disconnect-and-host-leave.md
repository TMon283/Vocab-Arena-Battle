# ADR-MOB-011: Disconnect, forfeit and host-leave policy

- **Status:** Accepted
- **Date:** 2026-12-10
- **Decider:** Hoàng Thái Minh (owner)

## Decision

- No forfeit in MVP. The server timer keeps running for a disconnected player: each open question times out at its deadline (12 s) followed by the normal 3 s stun, so the player always reaches completion and the match always resolves (worst case ≈ 15 × 15 s for 1v1, 20 × 15 s for 2v2).
- Reconnect restores state from `BATTLE_SNAPSHOT`.
- `BATTLE_LEAVE` is disabled: the server rejects it without changing match state.
- Host leaves the lobby before start: host role transfers to the earliest-joined remaining member; if no member remains, the room is cancelled. Host leaving during battle has no effect on scoring.

## Consequences

No new scoring rule is introduced.

## Related QA cases

B1-027, B2-017, RT-011, RT-012, ROOM-020
