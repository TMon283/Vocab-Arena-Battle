---
type: api-contract
project: Vocab Arena
version: v1
date: 2026-12-06
source: repo/docs/api/AUTH_API.md
---

# Accounts API — v1 (M4.1, ADR-002)

Session-cookie authentication: an `HttpOnly`, `SameSite=Lax` cookie, with `Secure` when `COOKIE_SECURE=true`. All JSON. The frontend calls these paths on its own origin through the Next.js rewrite.

**CSRF:** every `POST`/`PUT`/`DELETE` outside `/api/v1/practice/**` needs a CSRF token. Read it from `GET /api/v1/auth/csrf` → `{ "headerName": "X-CSRF-TOKEN", "token": "…" }` and send it in that header. Get a fresh token after sign-in, because the session id changes. Without the token the answer is `403`.

| Method & path | Body | Success | Errors |
|---|---|---|---|
| `GET /api/v1/auth/csrf` | — | `200` `{headerName, token}` | — |
| `POST /api/v1/auth/register` | `{loginName, password, nickname, avatarKey}` | `201` Me, signed in | `400` invalid data · `409` login name taken |
| `POST /api/v1/auth/login` | `{loginName, password}` | `200` Me, signed in | `401` wrong name **or** password (same body either way) · `429` 5 failures in 15 min for that login name |
| `POST /api/v1/auth/logout` | — | `204` | — |
| `GET /api/v1/me` | — | `200` Me | `401` not signed in |
| `PUT /api/v1/me/profile` | `{nickname, avatarKey}` | `200` Me | `400` · `401` |
| `GET /oauth2/authorization/google` | — | redirect to Google → back to `/profile` (first time) or `/` | only when Google is configured |

**Me:** `{ "id": "uuid", "nickname": "Bé Na", "avatarKey": "avatar-3", "provider": "LOCAL" | "GOOGLE", "needsProfile": false }`. The login name, password and hash are never returned.

**Rules** (`AccountRules`):
- Login name: 3–20 characters `[a-z0-9_]`, case-insensitive.
- Password: 8–72 bytes, stored as bcrypt.
- Nickname: 2–16 letters (Vietnamese included), digits, `_` or single spaces; a block list applies.
- Avatar: `avatar-1` … `avatar-8`.

**Google** ([[ADR-002-authentication|ADR-002]]): enabled only when the `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GOOGLE_*` environment variables are set. Only the OpenID `sub` is stored.

## Frontend (M4.2)
`/login`, `/register`, `/profile` and the account bar in the layout (`frontend/src/features/auth/`). The Google button shows only with `NEXT_PUBLIC_GOOGLE_SIGN_IN=true` in `frontend/.env.local`. Next.js rewrites `/oauth2/*` and `/login/oauth2/*` to the backend. Tests: 12 (LoginForm 4, RegisterForm 3, ProfileForm 2, AccountBar 3).

## Known gaps
- No registration rate limit yet (`shortcut:` in `AccountService`). Behind the Next.js proxy, every client shares one IP.
- Nickname block list is a placeholder until the content team supplies the real list.
- Sessions are in memory (one backend instance).

## Tests
`AccountRulesTest` (5), `AttemptLimiterTest` (3), `AuthApiIntegrationTest` (9: register, unique names, login, no account enumeration, 401/logout, CSRF 403, lock-out 429, validation, Google find-or-create, guest practice still public).
