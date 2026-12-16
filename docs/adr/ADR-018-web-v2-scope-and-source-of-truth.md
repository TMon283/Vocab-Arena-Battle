---
type: adr
id: ADR-018
status: Accepted
date: 2026-12-16
source: repo/docs/adr/ADR-018-web-v2-scope-and-source-of-truth.md
---

# ADR-018 — v2.0 returns to the web: one source of truth and the MVP scope

## Context
On 2026-12-10 the owner wrote a separate mobile v2.0 specification (Flutter + Flame Android app) in `D:\Project\Vocab Arena Mobile App\docs`. Working alone at about 6–8 hours a day, building and shipping an Android app (Flutter + Flame + APK) is not realistic in the MVP time frame. This repository already runs a complete 1v1 web game (M0–M6: auth, Solo, private rooms, WebSocket + reconnect, battle UI, character select, a tested battle domain). Two competing specifications (repository vs mobile folder) would make Claude Code build the wrong thing. Design: [[2026-12-16-web-v2-design]].

## Options
- **A. Merge into the repository.** SAD, GDDs and ADRs in `docs/` go to v2.0-web; the mobile folder becomes an archive. One source, matches `CLAUDE.md` and the vault.
- **B. Rewrite the mobile folder as the web spec; the repository holds only code.** Two sources that will disagree.

## Decision (owner, 2026-12-16): Option A
- The repository is the **only** source of truth. The mobile folder gets one line at the top of `SPEC_README.md`: "ARCHIVED 16/12/2026 — xem repo Vocab Arena Battle OV". The useful parts are kept in `docs/archive/mobile-v2/` as input only; when they conflict with the repository, the repository wins.
- Product: a responsive web app (desktop + mobile browser) on the existing stack ([[ADR-001-technology-stack|ADR-001]], [[ADR-016-persistence-and-migrations|ADR-016]], [[ADR-017-frontend-dependencies|ADR-017]]). **No Phaser**: battle animation uses sprite sheets with CSS `steps()` / the Web Animations API inside the Next.js app.
- **MVP web** = what the repository has today, plus:
  1. **2v2** — 20 questions per player, team score ≤ 40 ([[ADR-019-2v2-battle|ADR-019]]).
  2. **Flashcards** for signed-in accounts, stored on the server ([[ADR-021-flashcard-scheduler|ADR-021]]).
  3. **New roster** and CSS sprite animation for Basic / Ultimate / Stun ([[ADR-020-roster-and-art-pipeline|ADR-020]]).
  4. Responsive layout for desktop and phone.
- **After MVP (roadmap only, not specified):** teacher portal + LLM-assisted content, organisations/centres, guest progress storage and migration to an account, in-app report form, password reset by a teacher/admin.
- **Dropped (not on the roadmap):** Flutter, Flame, Drift/SQLite, APK, keystore, `/api/v1/app-version`, portrait lock, app-background handling, haptics, offline play, iOS / Google Play.
- Sign-in stays as [[ADR-002-authentication|ADR-002]] (login name + password, Google sign-in storing only `sub`). ADR-MOB-018 (username only, teacher resets passwords) is not adopted.

## Rules that must not change
15 questions (1v1) / 20 per player (2v2), 12 s per question, the 3rd correct answer in a row fires Ultimate instead of Basic, wrong/timeout = 3 s stun, the server decides, no HP/KO, characters have no stats.

## Consequences
- Rewritten in this change: SAD v2.0, Battle GDD v2.0, Character GDD v2.0 (files renamed `_v2.0`), ADR-019…021, `CLAUDE.md`, `.claude/rules/gameplay.md`, `BATTLE_API.md` (note only).
- `ROOM_API.md` is left alone until the owner commits the work in progress on it.
- Mobile ADRs not carried over: MOB-001/002/013/014 (stack, APK, deploy, portrait), 012 (same as [[ADR-012-completion-time-end-point|ADR-012]]), 016 (deleted), 018 (see above), 019 (Yuna moon theme — cancelled).

## Status
**Accepted by the owner on 2026-12-16.**
