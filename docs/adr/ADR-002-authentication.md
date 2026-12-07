---
type: adr
id: ADR-002
status: Accepted
date: 2026-12-06
source: repo/docs/adr/ADR-002-authentication.md
---

# ADR-002 — Authentication and guest access

## Context
SAD FR-ACC-001…005 require secure sign-in, nickname + preset avatar, and data minimisation. Most players are 10–15. Vietnam's Decree 13/2023/NĐ-CP, Art. 20, requires age verification before processing a child's personal data. For children aged 7 or older, it requires both the child's consent and the consent of a parent or guardian. That is a launch-gate topic for **ADR-008**, and this ADR is designed to collect as little as possible.

## Decision (owner, 2026-12-06)
1. **Two sign-in methods:**
   - **Registered account:** login name + password.
   - **Quick sign-in with Google** ("đăng nhập bằng Gmail").
2. **Registered accounts use a login name + password, with no email.** Nothing beyond what the game needs is collected. Password reset by email does not exist. A recovery path (for example, a reset by a parent or admin) is designed after MVP.
3. **Guests can use solo practice (`/practice`) without signing in.** Nothing is stored for guests. **1v1 rooms and battles require sign-in.** Signed-in players will later get their missed words saved for review (M5).
4. **No account linking in MVP.** A Google sign-in and a registered account are two separate accounts.
5. **New dependencies approved:** `spring-boot-starter-security`, `spring-boot-starter-oauth2-client` (and their test companions). Free, official Spring.

## Implementation (M4)
| Topic | Choice |
|---|---|
| Passwords | Spring Security `DelegatingPasswordEncoder` (bcrypt by default). Minimum 8 characters. Never logged or returned. |
| Login name | 3–20 characters `[a-z0-9_]`, case-insensitive, unique. It is **not** shown to other players. |
| Display identity | Separate **nickname** + **preset avatar** (FR-ACC-002). Nicknames are checked against a block list (Character GDD §12). |
| Google | OpenID Connect via `oauth2-client`. **Store only Google's stable subject id (`sub`)**, not the email address, name or photo. The player picks a nickname after the first sign-in. |
| Session | Server-side session with an `HttpOnly`, `SameSite=Lax` cookie (`Secure` in production). The same cookie authenticates the WebSocket handshake (M4, [[ADR-011-realtime-event-contract|ADR-011]]). No JWT. |
| Brute force | Rate-limit login and registration per IP and per login name (NFR-SEC-002). |
| CSRF | Spring Security CSRF protection for cookie-authenticated state-changing requests. |
| Frontend routing | `/api/*`, `/oauth2/*` and `/login/oauth2/*` are rewritten by Next.js to the backend, so the cookie stays first-party on one origin. |

shortcut: in-memory sessions (one backend instance); move to Spring Session JDBC/Redis when running more than one instance.

## Owner actions before Google sign-in works
1. Google Cloud Console → create a project → OAuth consent screen → OAuth client ID (Web application). Free.
2. Authorised redirect URI for local dev: `http://localhost:3000/login/oauth2/code/google`.
3. Put `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` in `.env`. **Never commit them.** `.env.example` gets placeholders only.

## Open points (tracked elsewhere)
- **ADR-008 (launch gate):** age verification and parental consent for players under 16, under current Vietnamese law. Decree 13/2023 and any newer data-protection law must be reviewed by a qualified lawyer. Until then: local development and an invite-only closed beta only.
- Google limits accounts for younger children (supervised accounts). Whether such accounts can sign in to third-party apps must be checked. Players without a usable Google account use a registered account.
- Password recovery without email: decide after MVP.

## Consequences
- The minimal-data design reduces risk: no email, no real name, no Google profile data.
- A player who forgets their password cannot recover it alone in MVP.
