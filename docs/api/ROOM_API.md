# Room API (M4.3, ADR-004)

Private 1v1 rooms. All endpoints need a signed-in session (401 otherwise) and a CSRF header on writes (fetch `/api/v1/auth/csrf` first, see AUTH_API.md). Creating or joining needs a finished profile (403 `PROFILE_REQUIRED`).

| Method | Path | Body | Result |
|---|---|---|---|
| POST | `/api/v1/rooms` | `{topic, level, direction}` | 201 RoomView (you become host; leaves any old room) |
| POST | `/api/v1/rooms/join` | `{code}` (case, spaces and dashes ignored) | 200 RoomView |
| GET | `/api/v1/rooms/current` | – | 200 RoomView, 404 if not in a room |
| PUT | `/api/v1/rooms/current/config` | `{topic, level, direction}` | 200 RoomView, host only, clears both ready flags |
| POST | `/api/v1/rooms/current/ready` | `{ready}` | 200 RoomView, needs 2 players |
| POST | `/api/v1/rooms/current/remove-guest` | – | 200 RoomView, host only; the guest cannot rejoin this room |
| POST | `/api/v1/rooms/current/leave` | – | 204; if the host leaves, the guest becomes host |

`topic` + `level` must be a playable group from `/api/v1/practice/options` (else 400 `INVALID_CONFIG`). `direction`: `EN_TO_VI` or `VI_TO_EN`.

RoomView (no account ids are ever sent):

```json
{"code":"ABC234","state":"OPEN|FULL|CLOSED","you":"HOST|GUEST",
 "host":{"nickname":"Bé Na","avatarKey":"avatar-3","ready":false},
 "guest":null,"topic":"animals","level":"A1","direction":"EN_TO_VI","bothReady":false}
```

Errors `{"error": REASON}`: `NOT_FOUND`/`NOT_MEMBER` 404, `FULL`/`NOT_FULL` 409, `REMOVED`/`NOT_HOST`/`PROFILE_REQUIRED` 403, `TOO_MANY_ATTEMPTS` 429 (10 wrong codes per 5 min per account), `INVALID_CONFIG` 400.

Rooms live in server memory: they close after 15 min idle (OPEN) or 30 min (FULL) and are lost on restart. The lobby polls `GET /current` every 2 s until the WebSocket gateway (M4.4, ADR-011).
