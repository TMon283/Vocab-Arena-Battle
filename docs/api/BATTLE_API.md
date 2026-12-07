# Battle API (M5.2, ADR-011)

The 1v1 battle runs over the same `/ws` WebSocket as the lobby ([[ROOM_API]]). Rules: Battle GDD v1.0. The server owns the clock, the answer key, score, streak, stun and result. Every server message is the [[ADR-011-realtime-event-contract|ADR-011]] envelope with `matchId` set:

```json
{"version":1,"eventId":"…","eventType":"QUESTION_STARTED","matchId":"…","sequence":42,"serverTimestamp":"…","payload":{…}}
```

`sequence` only goes up: drop a message whose sequence you have already seen. Times are ISO-8601 UTC, durations are in ms. `side` is `YOU` or `OPPONENT` from the receiver's point of view. No account ids are ever sent.

## Start

When both players in the room are ready, the room goes to `IN_MATCH` and both get `BATTLE_STATE` with `status: CREATED` and `startsAt` (a 3 s countdown). Then `BATTLE_STARTED` arrives and each player gets their first `QUESTION_STARTED`.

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
| `BASIC_ATTACK_EVENT` / `ULTIMATE_ATTACK_EVENT` | both | `{side, questionNumber}`. Ultimate replaces the basic attack on every 3rd correct answer in a row. |
| `PLAYER_STUN_STARTED` / `PLAYER_STUN_ENDED` | both | `{side, endsAt}` (3 s after a wrong answer or timeout) |
| `PLAYER_COMPLETED` | both | `{side, completionTimeMs}`; that player now waits for the other |
| `BATTLE_RESULT` | each player | `{outcome: WIN/LOSE/DRAW, you{correct, wrong, timeout, longestStreak, completionTimeMs}, opponent{…}, review[{questionNumber, prompt, correctText, yourText, outcome}]}`. `review` lists only your wrong and missed questions. Sent again on reconnect while the room is `AFTER_MATCH`. |

After `BATTLE_RESULT` the room goes to `AFTER_MATCH` (`ROOM_UPDATED`). Both players pressing ready again starts a rematch.

A player who disconnects keeps losing time: each missed question times out ([[ADR-003-disconnect-and-abandonment|ADR-003]]). Reconnecting sends `ROOM_UPDATED` and then `BATTLE_STATE` (or `BATTLE_RESULT`).
