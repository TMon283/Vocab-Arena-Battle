---
type: moc
project: Vocab Arena
status: active
updated: 2026-12-07
---

# Vocab Arena — Map of Content

> **Source of truth:** this folder is both the Git repository and the vault (ADR-013, amended). `docs/` holds the single copy of every project document. Update this MOC after adding or renaming project notes.

## Product & System Design
- [[SYSTEM_ANALYSIS_AND_DESIGN|Vocab Arena — System Analysis and Design (SAD v1.3)]]
- [[PROJECT_DISCOVERY_REPORT|Vocab Arena — Project Discovery Report (Phase 0)]]

## Game Design
- [[VOCAB_ARENA_GDD_BATTLE_SYSTEM_v2.0|Vocab Arena — Battle System v2.0]] *(approved; 1v1 + 2v2)*
- [[VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v2.0|Vocab Arena — Character System v2.0]] *(Akira · Yuna · Ren · Sora; v1.1 Anime Crossover is excluded)*

## Architecture Decisions
- [[ADR_INDEX|Vocab Arena — Architecture Decision Records]]
  - [[ADR-001-technology-stack|ADR-001 Technology stack]] ✅
  - [[ADR-002-authentication|ADR-002 Authentication]] ✅
  - [[ADR-004-room-lifecycle|ADR-004 Room lifecycle]] ✅
  - [[ADR-005-vocabulary-source|ADR-005 Vocabulary source]] ✅
  - [[ADR-009-translation-direction|ADR-009 Translation direction]] ✅
  - [[ADR-010-question-timer-start|ADR-010 Question timer start]] ✅
  - [[ADR-011-realtime-event-contract|ADR-011 Realtime event contract]] ✅
  - [[ADR-012-completion-time-end-point|ADR-012 Completion time end point]] ✅
  - [[ADR-013-repository-and-vault-separation|ADR-013 Repository & vault (repo = vault folder)]] ✅
  - [[ADR-014-implementation-order|ADR-014 Implementation order]] ✅
  - [[ADR-015-claude-tooling-policy|ADR-015 Claude tooling policy]] ✅
  - [[ADR-016-persistence-and-migrations|ADR-016 Persistence & dependencies]] ✅
  - [[ADR-017-frontend-dependencies|ADR-017 Frontend dependencies]] ✅

## Engineering
- Architecture: [[SYSTEM_ANALYSIS_AND_DESIGN#7. Proposed System Architecture|SAD §7]] and [[PROJECT_DISCOVERY_REPORT#9. Recommended Architecture|Discovery §9]]
- Data Model: [[SYSTEM_ANALYSIS_AND_DESIGN#8. Data Model|SAD §8]]
- Battle State Machine: [[SYSTEM_ANALYSIS_AND_DESIGN#9. Battle State Machine|SAD §9]]
- Solo practice API v1: [[PRACTICE_API]]
- Accounts API v1 (ADR-002): [[AUTH_API]]
- Room API v1 (ADR-004): [[ROOM_API]]
- Realtime Protocol: [[SYSTEM_ANALYSIS_AND_DESIGN#10. Realtime Protocol|SAD §10]] (contract: [[ADR-011-realtime-event-contract|ADR-011]])
- QA and Test Strategy: [[SYSTEM_ANALYSIS_AND_DESIGN#15. Testing Strategy|SAD §15]]
- M2 Battle domain tests: [[M2_BATTLE_DOMAIN_TESTS|M2 — test coverage & AC mapping]]
- M3 tests (generator, CSV, database): [[M3_QUESTION_GENERATOR_TESTS|M3 — test coverage]]
- Vocabulary content guide (format, workflow, CEFR-J attribution): [[backend/src/main/resources/content/vocabulary/CONTENT_GUIDE|CONTENT_GUIDE]]

## Planning
- Roadmap M0–M9: [[PROJECT_DISCOVERY_REPORT#10. Prioritized Implementation Roadmap (đã điều chỉnh)|Discovery §10]]

## Working with Claude
- [[CLAUDE|CLAUDE.md — agent instructions]]
- [[CLAUDE_OBSIDIAN_WORKFLOW|Claude + Obsidian workflow]]
- [[VAULT_STRUCTURE|Vault structure proposal]]
- [[README|README — repository overview]]

## Sync log
| Date | Notes updated | By |
|---|---|---|
| 2026-12-06 | SAD → v1.1; ADR-001, 010–015 and ADR_INDEX created in `docs/adr/`; Discovery Report finalized; MOC links repaired | Claude |
| 2026-12-06 | ADR-010 accepted; ADR-013 amended (repo = vault); SAD v1.2; Discovery Report v2.1; `git init`; backend skeleton (M1a) | Claude |
| 2026-12-06 | M2 battle domain (pure Java, 40 tests) + `docs/testing/M2_BATTLE_DOMAIN_TESTS.md` | Claude |
| 2026-12-06 | M2.12 review fixes (42 tests); M3.5 question generator (+11 tests); ADR-005/009/016 proposed | Claude |
| 2026-12-06 | ADR-005/009/016 accepted; SAD v1.3; M3.2–M3.4 (PostgreSQL, Flyway, CSV import, draft seed animals/food) + CONTENT_GUIDE | Claude |
| 2026-12-06 | Owner run: 67/67 tests green (M2 + M3, PostgreSQL via Testcontainers) | Claude |
| 2026-12-06 | M1b frontend skeleton (Next.js 16.5, Vitest, CSS Modules) + CI file (infra/ci/ci.yml, to copy to .github/workflows) + ADR-017 | Claude |
| 2026-12-06 | Vocabulary extended and approved by owner: animals A1 20 published; food A1 38 + A2 24 published; animals A2/B1 draft | Claude |
| 2026-12-06 | M3.7 solo practice: REST API + /practice page + docs/api/PRACTICE_API.md | Claude |
| 2026-12-06 | ADR-002 authentication accepted | Claude |
| 2026-12-06 | ADR-011 realtime contract accepted | Claude |
| 2026-12-06 | M4.1 accounts backend (register/login/Google, session cookie, CSRF) + AUTH_API | Claude |
| 2026-12-06 | M4.1 verified (95/95); M4.2 login/register/profile UI | Claude |
| 2026-12-07 | ADR-004 room lifecycle proposed | Claude |
| 2026-12-07 | ADR-004 accepted; M4.3 private rooms (domain, REST, /rooms lobby) + ROOM_API | Claude |
| 2026-12-07 | M4.3 verified (107/107); M4.4 WebSocket gateway /ws + lobby push (dep spring-boot-starter-websocket approved) | Claude |
| 2026-12-07 | Vault audit & repair: Obsidian Excluded files (`frontend/node_modules/`, `backend/build/`); MOC: Discovery §10 anchor, ROOM_API, README, CONTENT_GUIDE full path; existing document references turned into wikilinks; ADR-013 amended | Claude |
| 2026-12-07 | M4.4 verified (109/109); ADR-003 accepted (option A); M5 E2E in browser deferred to M9 | Claude |
| 2026-12-07 | M5.1 battle backend: match start/finish, server clock, V3 match tables, rematch | Claude |
| 2026-12-07 | M5.1 verified (113/113); M5.2 battle over WebSocket + BATTLE_API | Claude |
| 2026-12-07 | M5.2 verified (114/114); M5.3 battle + result UI (first playable MVP) | Claude |
| 2026-12-07 | M6 character catalog & select (4 characters, 8 skills, LOCK IN, 30 s auto-lock) | Claude |
