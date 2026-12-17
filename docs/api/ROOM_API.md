# Room API (M4.3, ADR-004)

Private 1v1 rooms. All endpoints need a signed-in session (401 otherwise) and a CSRF header on writes (fetch `/api/v1/auth/csrf` first, see [[AUTH_API|AUTH_API.md]]). Creating or joining needs a finished profile (403 `PROFILE_REQUIRED`).

| Method | Path | Body | Result |
|---|---|---|---|
| POST | `/api/v1/rooms` | `{topic, level, direction}` | 201 RoomView (you become host; leaves any old room) |
| POST | `/api/v1/rooms/join` | `{code}` (case, spaces and dashes ignored) | 200 RoomView |
| GET | `/api/v1/rooms/current` | – | 200 RoomView, 404 if not in a room |
| PUT | `/api/v1/rooms/current/config` | `{topic, level, direction}` | 200 RoomView, host only, clears both ready flags |
| POST | `/api/v1/rooms/current/ready` | `{ready}` | 200 RoomView, needs 2 players. When both are ready the match starts (`state: IN_MATCH`, ready flags reset). In `AFTER_MATCH`, both ready again = rematch |
| POST | `/api/v1/rooms/current/remove-guest` | – | 200 RoomView, host only; the guest cannot rejoin this room |
| POST | `/api/v1/rooms/current/leave` | – | 204; if the host leaves, the guest becomes host |

`topic` + `level` must be a playable group from `/api/v1/practice/options` (else 400 `INVALID_CONFIG`). `direction`: `EN_TO_VI` or `VI_TO_EN`.

RoomView (no account ids are ever sent):

```json
{"code":"ABC234","state":"OPEN|FULL|CLOSED","you":"HOST|GUEST",
 "host":{"nickname":"Bé Na","avatarKey":"avatar-3","ready":false},
 "guest":null,"topic":"animals","level":"A1","direction":"EN_TO_VI","bothReady":false}
```

States: `OPEN` → `FULL` → `IN_MATCH` → `AFTER_MATCH` → (rematch → `IN_MATCH`) or `CLOSED`. During `IN_MATCH`, config, ready, remove-guest, leave, create and join all return 409 `IN_MATCH` ([[ADR-003-disconnect-and-abandonment|ADR-003]]: no leaving a match). `AFTER_MATCH` closes after 10 min idle.

Errors `{"error": REASON}`: `NOT_FOUND`/`NOT_MEMBER` 404, `FULL`/`NOT_FULL`/`IN_MATCH` 409, `REMOVED`/`NOT_HOST`/`PROFILE_REQUIRED` 403, `TOO_MANY_ATTEMPTS` 429 (10 wrong codes per 5 min per account), `INVALID_CONFIG` 400.

Rooms live in server memory: they close after 15 min idle (OPEN) or 30 min (FULL) and are lost on restart.

## Realtime

`GET /ws` (WebSocket, M4.4): needs the signed-in session cookie and an `Origin` listed in `FRONTEND_ORIGIN` (403 otherwise, 401 when not signed in). The browser connects to `/ws` on the page's own origin (Next.js proxies it to the backend, like `/api`) unless `NEXT_PUBLIC_WS_URL` is set. `FRONTEND_ORIGIN` may list several origins, comma-separated. Server → client only for now; every message is the [[ADR-011-realtime-event-contract|ADR-011]] envelope:

```json
{"version":1,"eventId":"…","eventType":"ROOM_UPDATED","matchId":null,"sequence":42,
 "serverTimestamp":"2026-12-07T10:00:00Z","payload":{…RoomView…}}
```

| eventType | payload | When |
|---|---|---|
| `ROOM_UPDATED` | RoomView as this player sees it | on connect, and after any change to the player's room |
| `ROOM_LEFT` | `null` | on connect when not in a room, or after the player left / was removed / the host closed it |

The client keeps no state of its own: on every (re)connect the server sends the current state. Rooms that expire on their own are not pushed; the next action returns 404.
