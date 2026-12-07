---
type: adr
id: ADR-004
status: Accepted
date: 2026-12-07
source: repo/docs/adr/ADR-004-room-lifecycle.md
---

# ADR-004 — Private room lifecycle: codes, expiry, host, rematch

## Context
SAD FR-ROOM-001…004 and journey B describe private 1v1 rooms with a short, expiring, non-sequential code; capacity 2; host-only configuration; a ready check. GDD Battle §10 has a **Rematch** button. Players are 10–18 ([[ADR-002-authentication|ADR-002]]: rooms require sign-in). Disconnects *during* a match belong to ADR-003, not this ADR.

## Proposal

### 1. Room code
- **6 characters** from a 31-letter alphabet without look-alikes: `ABCDEFGHJKMNPQRSTUVWXYZ23456789` (no 0/O, 1/I/L). About 887 million combinations, generated with `SecureRandom`, unique among open rooms.
- Typed case-insensitively; spaces and dashes are ignored, so `ab3-k7q` = `AB3K7Q`.
- **Anti-guessing:** an account that enters 10 wrong codes within 5 minutes is blocked from joining for 5 minutes (HTTP 429), with the same per-key limiter as login.

### 2. Who can join
- Both players must be **signed in with a completed profile** (nickname + avatar).
- Capacity is **2: host + guest**. A third person gets "Phòng đã đủ người".
- **One room per account at a time.** Creating or joining another room leaves the current one.
- Other players see only the nickname and avatar. **No chat** in MVP (SAD FR-UI-004).

### 3. States
```
OPEN (waiting for guest) → FULL (2 players: config + ready) → IN_MATCH → AFTER_MATCH → (rematch → IN_MATCH) | CLOSED
```

### 4. Host configuration (ADR-009)
- Only the host sets **topic × level** (from the playable groups) and **direction** (`EN_TO_VI` / `VI_TO_EN`).
- The config can change only **before** the match. **Any change clears both ready flags**, so nobody starts a match they did not see.
- The match **snapshots** the config at start (FR-VOC-007).

### 5. Ready and start
- When both players are ready, the server starts the match: character select (from M6; skipped before M6) → countdown → battle.
- Either player can un-ready before the start.

### 6. Leaving, host transfer and removing a guest
- **Guest leaves before the match:** the seat opens again (state back to OPEN).
- **Host leaves before the match:** **the guest becomes the host.** If nobody is left, the room closes.
- **The host can remove the guest before the match** (for example, a stranger got the code). A removed account **cannot rejoin that room**. This is a child-safety measure.
- During a match → ADR-003.

### 7. Expiry (server-side cleanup)
| Situation | Room closes after |
|---|---|
| OPEN with no guest | **15 minutes** |
| FULL with no activity (no ready / config / leave) | **30 minutes** |
| AFTER_MATCH with no rematch | **10 minutes** |
A closed room's code stops working immediately. Codes are random, so later reuse is harmless.

### 8. Rematch
- After the result, both players press **"Đấu lại"**. A new match starts in the same room with **the same config and a new set of 15 questions**.
- The host may change the config first; as in §4, this clears the ready flags.
- If one player leaves, the other stays in the room as host, which goes back to OPEN.

### 9. Storage
- **Rooms live in backend memory** (single instance, [[ADR-001-technology-stack|ADR-001]]). They are short-lived and need no history.
- **Matches and their answers are stored in PostgreSQL (M5)** for results and vocabulary review.
- shortcut: rooms are lost on a server restart, and players must create a new room; move them to Redis/PostgreSQL when running more than one instance.

## Alternatives considered
- **8-character codes:** harder to guess but harder to read out to a friend. The limiter in §1 makes 6 characters enough.
- **Close the room when the host leaves:** simpler, but the guest loses the room for no reason.
- **No guest removal:** simpler, but weaker child safety.

## Consequences
- Room REST/WS API (M4.3–M4.4) follows these states. Tests: code format and normalisation, capacity, one room per account, config change clears ready, host transfer, removed guest cannot rejoin, each expiry rule, rematch.
- The times in §7 can be tuned after playtest without changing the design.

## Status
**Accepted by the owner on 2026-12-07.**
