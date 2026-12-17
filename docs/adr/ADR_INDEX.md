---
type: adr-index
project: Vocab Arena
updated: 2026-12-16
source: repo/docs/adr/ADR_INDEX.md
---

# ADR Index — Vocab Arena

ADR format: Context · Options · Decision/Recommendation · Consequences · Status.

| ADR | Title | Status | Needed by |
|---|---|---|---|
| [[ADR-001-technology-stack\|ADR-001]] | Technology stack (Phaser part superseded by ADR-018) | ✅ Accepted 2026-12-06 | M1 |
| [[ADR-002-authentication\|ADR-002]] | Authentication (login name + password, Google sign-in) & guest access | ✅ Accepted 2026-12-06 | M4 |
| [[ADR-003-disconnect-and-abandonment\|ADR-003]] | Disconnect: clock keeps running, missed questions time out, no forfeit | ✅ Accepted 2026-12-07 | M5 |
| [[ADR-004-room-lifecycle\|ADR-004]] | Room codes, expiry, host transfer, rematch | ✅ Accepted 2026-12-07 | M4.3 |
| [[ADR-005-vocabulary-source\|ADR-005]] | Vocabulary source, editorial workflow, CEFR mapping | ✅ Accepted 2026-12-06 | M3.4 |
| ADR-006 | Hosting, DB provider, CDN, expected concurrency | ⏳ Open | M9 |
| ADR-007 | Public matchmaking in MVP (default: private rooms only) | ⏳ Open | — |
| ADR-008 | Legal/guardian flow, online game classification | ⏳ Open | Beta gate |
| [[ADR-009-translation-direction\|ADR-009]] | Translation direction per room vs mixed | ✅ Accepted 2026-12-06 | M3/M4 |
| [[ADR-010-question-timer-start\|ADR-010]] | When the 12 s question timer starts | ✅ Accepted 2026-12-06 | M2 |
| [[ADR-011-realtime-event-contract\|ADR-011]] | Unified realtime event contract | ✅ Accepted 2026-12-06 | M4 |
| [[ADR-012-completion-time-end-point\|ADR-012]] | Completion time end point at question 15 | ✅ Accepted 2026-12-06 | M2 |
| [[ADR-013-repository-and-vault-separation\|ADR-013]] | Repository location, Git, vault (amended: repo = vault folder) | ✅ Accepted 2026-12-06 | M0 |
| [[ADR-014-implementation-order\|ADR-014]] | M2 battle domain before M3 vocabulary | ✅ Accepted 2026-12-06 | M2 |
| [[ADR-015-claude-tooling-policy\|ADR-015]] | Claude plugin/skill usage policy | ✅ Accepted 2026-12-06 | All |
| [[ADR-016-persistence-and-migrations\|ADR-016]] | Persistence (JDBC + Flyway + Testcontainers) and new dependencies | ✅ Accepted 2026-12-06 | M3.2 |
| [[ADR-017-frontend-dependencies\|ADR-017]] | Frontend dependencies (Next.js 16.5, Vitest, Prettier) and CSS Modules | ✅ Accepted 2026-12-06 | M1b |
| [[ADR-018-web-v2-scope-and-source-of-truth\|ADR-018]] | v2.0 back to web: repo is the only source of truth; MVP = 1v1 + 2v2 + Flashcard + new roster (mobile spec archived) | ✅ Accepted 2026-12-16 | v2.0 |
| [[ADR-019-2v2-battle\|ADR-019]] | 2v2: 20 questions per player, team ≤ 40, host assigns teams, tie-break = max completion time, round-robin cosmetic target | ✅ Accepted 2026-12-16 | v2.0 |
| [[ADR-020-roster-and-art-pipeline\|ADR-020]] | New roster themes (Akira Ice-Lightning, Yuna Frost, Ren Flame, Sora Violet) and Blender → sprite → CSS pipeline | ✅ Accepted 2026-12-16 | v2.0 |
| [[ADR-021-flashcard-scheduler\|ADR-021]] | Flashcards for accounts, `interval-v1` scheduler | ✅ Accepted 2026-12-16 | v2.0 |
| [[ADR-022-per-player-question-order\|ADR-022]] | Same question set, per-player order of questions and options | ✅ Accepted 2026-12-17 | v2.0 |

Rules: do not change a GDD rule without a new ADR and owner approval. Superseded ADRs are kept and marked, never deleted. Mobile ADRs (`ADR-MOB-*`) live only in `docs/archive/mobile-v2/adr/` as input; they are not part of this index ([[ADR-018-web-v2-scope-and-source-of-truth|ADR-018]]).
