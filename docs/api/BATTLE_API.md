# Battle API (M5.2, ADR-011)

The 1v1 battle runs over the same `/ws` WebSocket as the lobby ([[ROOM_API]]). Rules: Battle GDD v2.0 (1v1 part, unchanged from v1.0). The server owns the clock, the answer key, score, streak, stun and result. Every server message is the [[ADR-011-realtime-event-contract|ADR-011]] envelope with `matchId` set:

```json
{"version":1,"eventId":"…","eventType":"QUESTION_STARTED","matchId":"…","sequence":42,"serverTimestamp":"…","payload":{…}}
```

`sequence` only goes up: drop a message whose sequence you have already seen. Times are ISO-8601 UTC, durations are in ms. `side` is `YOU` or `OPPONENT` from the receiver's point of view. No account ids are ever sent.

> **Will change for v2.0 (code phase, not yet implemented):** 2v2 ([[ADR-019-2v2-battle|ADR-019]]) extends `side` (`YOU`/`OPPONENT`) to player + team, adds team scores and a presentation target on attack events; the new roster ([[ADR-020-roster-and-art-pipeline|ADR-020]], migration V5) changes the `element` enum to `ICE_LIGHTNING/ICE/FIRE/VIOLET` and the skills. Payload details are written when that code is built; the [[ADR-011-realtime-event-contract|ADR-011]] envelope stays.

## Character catalog (M6)

`GET /api/v1/characters` (signed in): the playable roster (today the v1.0 themes; v2.0 after V5), each with `code, displayName, title, element (FIRE/ICE/WIND/LIGHT), archetype, shortBio`, asset keys, and `skills[{code, displayName, type: BASIC/ULTIMATE, trigger, animationKey, vfxKey, sfxKey, durationMs}]`. Characters are cosmetic: there are no stats.

## Start

When both players in the room are ready, the room goes to `IN_MATCH` and both get `BATTLE_STATE` with `status: CREATED`, `selectUntil` (30 s from now) and `startsAt: null`. This is **character select** (Character GDD §7):

- `{"type":"CHARACTER_PICK","characterId":"akira"}` highlights a character; `{"type":"CHARACTER_LOCK","characterId":"akira"}` is LOCK IN. Both players may pick the same character (mirror match). A locked choice is final.
- An unknown id, a change after LOCK IN, or a late command gets `COMMAND_REJECTED` `{reason: "CHARACTER_REFUSED"}`.
- After every pick or lock, both get a new `BATTLE_STATE` (`yourCharacter, yourLocked, opponentCharacter, opponentLocked`).
- When both are locked, or after 30 s (owner decision 2026-12-07: whoever is left gets their highlighted character, or a random one), `BATTLE_STATE` arrives with `startsAt` (a 3 s countdown). Then `BATTLE_STARTED` arrives and each player gets their first `QUESTION_STARTED`. The locked character is stored with the match (`match_players.character_code`).

## Client → server

```json
{"type":"BATTLE_ANSWER_SUBMIT","requestId":"<uuid, ≤64 chars>","questionNumber":3,"optionId":"…"}
```

`requestId` makes a resend harmless: an answer is never scored twice. Anything else gets `COMMAND_REJECTED` `{reason: "INVALID_COMMAND"}`.

## Server → client

| eventType | To | payload |
|---|---|---|
| `BATTLE_STATE` | one player | snapshot: `matchId, status (CREATED/IN_PROGRESS), startsAt, yourStatus, yourCorrect, yourStreak, stunEndsAt, question {number, prompt, options[{id,text}], deadline} or null, opponentStatus, opponentCorrect`. Sent at match creation and on every (re)connect ([[ADR-003-disconnect-and-abandonment|ADR-003]]). |
| `BATTLE_STARTED` | both | `{startedAt}` |
| `QUESTION_STARTED` | that player | `{number, prompt, options[{id,text}], deadline}`. Never contains the answer key. |
| `ANSWER_RESULT` | that player | `{questionNumber, outcome: CORRECT/WRONG/TIMEOUT, selectedOptionId (null on timeout), correctOptionId}` for the question that just closed |
| `ANSWER_REJECTED` | that player | `{questionNumber, requestId, reason}`: `PLAYER_STUNNED`, `NOT_CURRENT_QUESTION`, `ANSWER_TOO_LATE`, `UNKNOWN_OPTION`, `PLAYER_COMPLETED`, `MATCH_NOT_IN_PROGRESS`, … Nothing changed. |
| `PLAYER_PROGRESS_UPDATED` | the opponent | `{side: OPPONENT, questionNumber, correctCount}` after each answer or timeout of the other player |
| `BASIC_ATTACK_EVENT` / `ULTIMATE_ATTACK_EVENT` | both | `{side, questionNumber, characterId, skillId, animationKey, vfxKey, sfxKey}`: keys come only from the catalog whitelist (Character GDD §10.3). Ultimate replaces the basic attack on every 3rd correct answer in a row. |
| `PLAYER_STUN_STARTED` / `PLAYER_STUN_ENDED` | both | `{side, endsAt, characterId}` (3 s after a wrong answer or timeout) |
| `PLAYER_COMPLETED` | both | `{side, completionTimeMs}`; that player now waits for the other |
| `BATTLE_RESULT` | each player | `{outcome: WIN/LOSE/DRAW, you{correct, wrong, timeout, longestStreak, completionTimeMs}, opponent{…}, review[{questionNumber, prompt, correctText, yourText, outcome}]}`. `review` lists only your wrong and missed questions. Sent again on reconnect while the room is `AFTER_MATCH`. |

After `BATTLE_RESULT` the room goes to `AFTER_MATCH` (`ROOM_UPDATED`). Both players pressing ready again starts a rematch.

A player who disconnects keeps losing time: each missed question times out ([[ADR-003-disconnect-and-abandonment|ADR-003]]). Reconnecting sends `ROOM_UPDATED` and then `BATTLE_STATE` (or `BATTLE_RESULT`).
