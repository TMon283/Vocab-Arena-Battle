# VOCAB ARENA — SYSTEM ANALYSIS & DESIGN (SAD)

**Document ID:** VA-SAD-001  
**Version:** 1.3  
**Status:** Approved baseline — technology stack accepted (ADR-001, 2026-12-06); remaining open decisions tracked in `docs/adr/ADR_INDEX.md`  
**Product:** Vocab Arena — Anime-style English Vocabulary Battle  
**Audience:** Product owner, analyst, UX/UI, frontend, backend, QA, DevOps, content and art teams

> Source-of-truth note: This SAD uses `VOCAB_ARENA_GDD_BATTLE_SYSTEM_v1.0.md` and the **original** `VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v1.0.md` as game-design inputs. Do not use `VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v1.1_ANIME_CROSSOVER.md` or replace the original four original-IP characters with licensed anime characters. The original Character System roster is Akira, Yuna, Ren and Sora.

---

## Change log

| Version | Date | Change |
|---|---|---|
| 1.0 | 2026-12-06 | Proposed baseline |
| 1.1 | 2026-12-06 | Owner decisions after Phase 0 discovery: ADR-001, ADR-012, ADR-013, ADR-014, ADR-015 accepted. No battle rule changed. |
| 1.2 | 2026-12-06 | ADR-010 accepted (per-player question timer); ADR-013 amended (repository root = vault folder). No battle rule changed. |
| 1.3 | 2026-12-06 | ADR-005, ADR-009, ADR-016 accepted. Implementation note §8: vocabulary is stored as `vocabulary_items` with a `meanings_vi TEXT[]` column and one topic per row (a simplification of `vocabulary_translations` + `vocabulary_topic_map`; see V1 migration). |

---

# 1. Executive Summary

Vocab Arena is a web-based, multiplayer English vocabulary learning game for users aged 10–18. The product combines multiple-choice vocabulary practice with an anime-inspired 1v1 battle presentation. Two players receive the same 15-question set in the same order, but answer independently. Correct answers trigger the selected character's Basic Attack, or Ultimate when the answer completes a streak of three correct answers. An incorrect answer or timeout gives no point, resets the streak and applies a three-second stun. The player with more correct answers wins. If correct counts tie, the lower server-measured completion time wins; if that also ties, the match is a draw.

The battle animation is presentation, not combat simulation: there is no HP/KO victory condition and no character stat advantage. Character identity comes from art direction, animation, VFX, SFX and skill presentation. The first roster is the original character set in Character System v1.0: Akira (Fire), Yuna (Ice), Ren (Wind), Sora (Light).

This document defines a proposed system architecture and delivery baseline. The first implementation task is repository and environment discovery. The team must not assume that the proposed stack is already selected or configured.

# 2. Source Documents, Precedence and Decisions

## 2.1 Design inputs

1. [[VOCAB_ARENA_GDD_BATTLE_SYSTEM_v1.0|VOCAB_ARENA_GDD_BATTLE_SYSTEM_v1.0.md]] — authoritative battle rules.
2. [[VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v1.0|VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v1.0.md]] — authoritative original-IP character design, character data, skills, animation states, asset pipeline and selection flow.
3. Product brief in project conversations — web/app, English vocabulary translation, private rooms, room codes, solo practice and 1v1 competition, target age 10–18.
4. Screenshot of Claude plugin/skill list — available integrations to inspect at runtime: Figma, Find skills, Headroom skill, Ponytail, roblox-dev, skill-creator, Superpowers, Unity, Unreal Engine Skills and Vercel.

## 2.2 Explicit exclusions

- Do not use Character System v1.1 Anime Crossover.
- Do not implement Yuji Itadori, Tanjiro, Naruto, Luffy or any other third-party anime IP as product characters.
- Do not copy third-party anime names, character likenesses, costumes, signature techniques, logos, music or other protected assets.
- Do not introduce HP-based victory, damage-based winner calculation, pay-to-win stats, gacha or real-time action combat.
- Do not silently change the GDD rules. Raise conflicts as an ADR (Architecture Decision Record) and request approval.

## 2.3 Requirements that are fixed by GDD v1.0

| ID | Rule |
|---|---|
| BR-001 | 1v1 real-time quiz battle |
| BR-002 | 15 questions per player, same questions and order for both players |
| BR-003 | Four multiple-choice options per question |
| BR-004 | Maximum 12 seconds per question (configurable between matches, immutable during a match) |
| BR-005 | Correct answer = +1 correct; trigger Basic Attack unless the answer completes a three-correct streak |
| BR-006 | Every third consecutive correct answer triggers Ultimate instead of Basic for that answer |
| BR-007 | Wrong answer or timeout = 0 point, streak reset, three-second stun |
| BR-008 | Each player advances independently; a faster player does not wait for the opponent |
| BR-009 | A player who finishes all 15 questions waits; no more answers or attacks |
| BR-010 | Match resolves after both players finish |
| BR-011 | Winner is determined by correct count; tie-break by lower completion time; exact tie = draw |
| BR-012 | Completion time is server-measured from battle start to final accepted answer and includes stun time incurred between questions; it stops when the server records the result of question 15 (no stun is added after question 15 — ADR-012) |
| BR-013 | No HP/KO or damage-based winner calculation |
| BR-014 | Character choice changes only presentation, not learning outcomes or competitive advantage |
| BR-015 | Animation/VFX never blocks question progression or changes authoritative battle state |
| BR-016 | A hit reaction caused by an opponent is visual only and must not stun or block answering |
| BR-017 | Provide reduced-motion settings and avoid gore, intense flashing and age-inappropriate character presentation |

## 2.4 Clarifications to preserve

- The question timer and stun are separate: the 12-second answer window ends first; wrong/timeout then applies a 3-second lock before the next question opens.
- A wrong answer is submitted once only. No repeated guessing on the same question.
- Correct streak resets on wrong answer or timeout. On the third consecutive correct answer, emit Ultimate and reset the streak to zero.
- The GDD calls the time tie-break “completion time”. Use server timestamps, not client clocks.
- **Completion time end point (ADR-012, accepted 2026-12-06):** completion time stops at the server timestamp when the result of question 15 is recorded (accepted answer time, or the question deadline on timeout). If question 15 is wrong or times out, the player still gets 0 for it and the streak resets; the 3-second stun animation may play, but those 3 seconds are not added to completion time because there is no next question to wait for.
- If players finish at different times, the first finisher remains in `WAITING_FOR_OPPONENT`; match result is not final until both finish or an explicit disconnect/forfeit policy is approved.
- Disconnect, reconnect, abandonment, draw handling for disconnects and rematch policy need product approval before ranked matchmaking. For MVP, private-room friendly matches can use a clearly disclosed reconnect grace period and mark unresolved abandonment separately rather than silently awarding a win.

# 3. Product Goals and Non-Goals

## 3.1 Goals

- Make vocabulary practice engaging through visible character reactions and skill animation.
- Enable solo practice and private 1v1 rooms with room codes.
- Make answer correctness the primary determinant of success.
- Provide useful post-match learning feedback: missed words, accuracy, answer time and review.
- Support a small team through data-driven character definitions and reusable rendering components.
- Support desktop and mobile browser layouts.
- Treat children and teens as a protected audience.

## 3.2 Non-goals for MVP

- 2v2, guilds, tournaments, global ranked seasons.
- Open-world movement, action combat, physics combat or character progression stats.
- User-generated chat, voice chat, public direct messaging or open friend discovery.
- Paid random rewards, loot boxes, stat boosts or paid competitive advantages.
- Third-party anime crossover content.
- Native mobile applications unless separately approved.
- AI-generated vocabulary/answer content in live ranked matches without editorial validation.

# 4. Users, Roles and Core Journeys

## 4.1 Roles

- **Guest/Visitor:** views public product information; may try a limited demo if allowed by privacy policy.
- **Player:** practices solo, creates/joins a private room, selects a character and plays.
- **Room Host:** configures topic, difficulty and translation direction; starts a private match.
- **Content Editor/Admin:** curates vocabulary, distractors, topic tags and publication status.
- **Support/Moderator:** handles reports and account safety requests; no unrestricted access to child data.
- **Parent/Guardian (future/where required):** consent, supervision and account-related controls, subject to legal review.

## 4.2 Primary journeys

### A. Solo practice
1. User signs in or enters the permitted guest mode.
2. Selects topic, difficulty and direction (EN→VI or VI→EN).
3. Receives a question, selects one of four options.
4. Sees correctness feedback and explanation.
5. Continues through a practice set.
6. Reviews missed words and optionally repeats them.

Solo practice should reuse the vocabulary/question domain but not need the multiplayer room/battle orchestration.

### B. Private 1v1
1. Player creates a room.
2. Host selects topic, difficulty, translation direction and question settings.
3. Server creates a short room code with expiry and capacity two.
4. Second player joins using the code.
5. Both players select one of the available original characters and lock in.
6. Server freezes match configuration and creates a common 15-question set.
7. Both players answer independently.
8. Server resolves the match and sends result plus review data.

### C. Post-match review
1. Show winner/draw and character victory/defeat presentation.
2. Show correct, wrong, timeout, accuracy and completion time.
3. Show vocabulary missed by the player with correct meaning and optional example.
4. Offer review practice; never shame or publicly expose a child's mistakes.

# 5. Functional Requirements

## 5.1 Account and profile

- FR-ACC-001: Support secure account registration/login using a provider/flow approved after technical and legal review.
- FR-ACC-002: Use nickname and avatar; do not require public real name.
- FR-ACC-003: Store only data necessary for product operation.
- FR-ACC-004: Provide account deletion/request workflow and retention policy.
- FR-ACC-005: Add age-appropriate consent and parental flows only after jurisdictional legal review.

## 5.2 Vocabulary/content

- FR-VOC-001: Store vocabulary as canonical entries, not duplicated text embedded in quiz records.
- FR-VOC-002: Support English term, Vietnamese meaning, part of speech, CEFR level, topic tags, pronunciation/audio key and example sentence where curated.
- FR-VOC-003: Support multiple accepted translations where linguistically valid.
- FR-VOC-004: Distractors must be plausible but unambiguous for the target level.
- FR-VOC-005: Every published question must have exactly one correct option in MVP.
- FR-VOC-006: Admin/editor can draft, review, publish, unpublish and version vocabulary/question content.
- FR-VOC-007: A match snapshots question content/version so later edits do not alter an active match.

## 5.3 Room and match

- FR-ROOM-001: Create private room with unique, expiring, non-sequential room code.
- FR-ROOM-002: Room capacity is two players for MVP.
- FR-ROOM-003: Host selects topic, difficulty and translation direction.
- FR-ROOM-004: Server validates both players are ready and have locked characters.
- FR-ROOM-005: Server generates the 15-question set and identical order for both players.
- FR-ROOM-006: Question progress is independent per player.
- FR-ROOM-007: Server validates every answer and deadline.
- FR-ROOM-008: Prevent duplicate answer submission and replayed requests.
- FR-ROOM-009: Apply three-second stun after wrong answer/timeout.
- FR-ROOM-010: Store match result and per-question answer history.
- FR-ROOM-011: Reconnect restores authoritative match state.
- FR-ROOM-012: Do not expose correct answers for future questions to clients before their question is closed. A client should receive only current question and options; server retains answer key.

## 5.4 Character

- FR-CHAR-001: Use the original four-character roster from Character System v1.0: Akira, Yuna, Ren, Sora.
- FR-CHAR-002: Each character has portrait, select artwork, battle atlas/renderer manifest, animation manifest, VFX manifest and SFX manifest.
- FR-CHAR-003: Each character has exactly one Basic and one Ultimate skill in MVP.
- FR-CHAR-004: Every character has equal competitive rules and no numerical gameplay advantage.
- FR-CHAR-005: Character selection supports mirror matches.
- FR-CHAR-006: Character ID is locked at match start.
- FR-CHAR-007: Client uses a whitelist mapping of character/skill IDs to local asset manifests; never executes arbitrary asset paths from server messages.
- FR-CHAR-008: Missing asset falls back to a generic animation/effect and must not break battle.

## 5.5 UI, accessibility and safety

- FR-UI-001: Responsive desktop and mobile layouts.
- FR-UI-002: Question and answer controls remain readable during animation.
- FR-UI-003: Reduced Motion option reduces camera shake, flash, particle density and movement.
- FR-UI-004: No open text/voice chat in MVP.
- FR-UI-005: Report/block and safety support flow must be considered before enabling public matchmaking.
- FR-UI-006: Provide clear timer, stun countdown and progress status.
- FR-UI-007: Avoid dark patterns, manipulative streak pressure or shame-based learning messages.

# 6. Non-Functional Requirements

| ID | Area | Requirement / target |
|---|---|---|
| NFR-PERF-001 | Web | Initial page should be usable quickly on mid-range mobile devices; measure real-world performance before setting final SLO |
| NFR-PERF-002 | Battle | Answer validation and event broadcast target p95 under 500 ms excluding network RTT; benchmark and revise |
| NFR-PERF-003 | Animation | Target 60 FPS on supported devices; graceful fallback to 30 FPS |
| NFR-REL-001 | Realtime | Reconnect must restore server-authoritative state without duplicate scoring |
| NFR-SEC-001 | Security | Server owns answer key, timer, score, streak, stun and match result |
| NFR-SEC-002 | Security | Rate-limit login, room creation/join, answer submissions and admin endpoints |
| NFR-SEC-003 | Security | Validate payload schema, authorization and room membership on every event |
| NFR-PRIV-001 | Privacy | Minimize personal data; avoid public real names, exact location and unnecessary birth-date collection |
| NFR-PRIV-002 | Privacy | Define retention, deletion, access control and incident response |
| NFR-ACCESS-001 | Accessibility | Keyboard navigation, visible focus, sufficient contrast and reduced motion |
| NFR-MAINT-001 | Maintainability | Modular domain boundaries, automated tests, documented API/event contracts |
| NFR-OBS-001 | Observability | Structured logs, metrics and trace/correlation IDs; never log passwords, tokens or full child profiles |

Targets are initial engineering targets, not guarantees. Validate them with load tests and supported-device testing.

# 7. Proposed System Architecture

## 7.1 Architecture decision status

The product is a web application. A proposed implementation is:

- **Frontend:** Next.js + TypeScript.
- **Battle presentation:** Phaser 3 embedded in the web client for 2D character scene, animation and VFX.
- **Backend:** Spring Boot (Java) modular monolith with REST for ordinary operations and WebSocket/STOMP or a simpler authenticated WebSocket protocol for realtime match events.
- **Database:** PostgreSQL.
- **Realtime cache/presence:** Redis when needed for room presence, distributed coordination or horizontal scaling; not mandatory for the first local prototype.
- **Asset delivery:** object storage/CDN with versioned asset manifests.
- **Deployment:** Vercel can host frontend if project constraints fit; backend/database require a separate compatible host. Do not assume Vercel hosts the Spring Boot backend.
- **Design:** Figma for wireframes/components if connector access is available.
- **Documentation:** Markdown source of truth mirrored/linked from an Obsidian vault.

**Decision status (ADR-001, accepted 2026-12-06):** the owner approved Next.js + TypeScript, Phaser 3, Java Spring Boot built with **Gradle Kotlin DSL (`build.gradle.kts`)**, PostgreSQL and WebSocket. Redis is added only when the architecture demonstrably needs it (for example multi-instance presence), via a new ADR. Discovery (2026-12-06) found no existing application code, so no migration is involved.

**Repository and vault layout (ADR-013, amended 2026-12-06):** the Git repository root is the Obsidian vault folder `D:\Project\Vocab Arena Battle\Vocab Arena Battle OV`. Docs in `docs/` are both repository docs and vault notes (single copy); code lives in `backend/`, `frontend/`, `contracts/` and `infra/`; `.obsidian/` is git-ignored.

## 7.2 Logical components

1. **Web UI:** authentication, dashboard, room lobby, character select, practice, battle HUD, result and review.
2. **Battle Renderer:** Phaser scene, character sprite/skeletal renderer, animation controller, VFX/SFX controller, reduced-motion handling.
3. **API Layer:** account/profile, vocabulary, room, character catalog, history and admin content APIs.
4. **Room Service:** room lifecycle, host permissions, room code, readiness and player presence.
5. **Battle Orchestrator:** match creation, question progression, server timers, answer validation, stun, streak, completion and result.
6. **Vocabulary Service:** content selection, distractor generation from curated pool, question snapshot.
7. **Character Catalog:** validated character/skill manifests and playable status.
8. **Persistence:** users, rooms/matches, question snapshots, answer events, vocabulary and review data.
9. **Realtime Gateway:** authenticated event transport, sequence numbers, replay protection and reconnect snapshots.
10. **Admin/Content Tooling:** vocabulary review and character/asset manifest validation.

## 7.3 Context diagram

```mermaid
flowchart LR
  P1[Player A Browser] <-->|HTTPS + WebSocket| APP[Vocab Arena Platform]
  P2[Player B Browser] <-->|HTTPS + WebSocket| APP
  ADM[Content Admin] <-->|HTTPS| APP
  APP <--> DB[(PostgreSQL)]
  APP <--> REDIS[(Redis - optional)]
  APP --> CDN[Asset Storage / CDN]
  APP --> OBS[Logs / Metrics / Traces]
```

## 7.4 Backend module boundaries

Suggested packages (adapt to repository conventions):

```text
com.vocabarena
  identity/
  profile/
  vocabulary/
  question/
  character/
  room/
  battle/
  learning/
  admin/
  realtime/
  shared/
```

Keep domain logic independent of transport. WebSocket handlers should call application services; they must not implement scoring rules directly.

## 7.5 Frontend module boundaries

```text
src/
  app/
  features/
    auth/
    dashboard/
    practice/
    room/
    character-select/
    battle/
    results/
    vocabulary-review/
  game/
    scenes/
    characters/
    animation/
    vfx/
    audio/
    manifests/
  components/
  lib/
    api/
    realtime/
    validation/
  types/
```

The battle renderer should receive typed presentation events and snapshots. It must not calculate correctness, score or winner.

# 8. Data Model

Use relational storage for durable business data. Store immutable match snapshots and event records for auditability.

## 8.1 Core entities

- `users`: internal ID, auth subject, nickname, avatar key, status, created/updated timestamps.
- `user_preferences`: locale, reduced-motion, sound settings and privacy preferences.
- `vocabulary_items`: English term, Vietnamese meaning, part of speech, CEFR level, pronunciation key, example and publication status.
- `vocabulary_translations`: optional accepted meanings/translations for a vocabulary item.
- `topics`: topic catalog.
- `vocabulary_topic_map`: many-to-many topic assignment.
- `quiz_questions`: published question template/version, prompt, direction, difficulty and status.
- `quiz_options`: four options and correct flag; correct flag never sent to client before closure.
- `characters`: stable character code, display name, title, element, bio, playable flag and manifest keys.
- `character_skills`: character, skill type, display name, trigger, animation/VFX/SFX keys and duration target.
- `rooms`: room code hash/value, host, status, config, capacity, expiry.
- `room_members`: room, user, readiness, selected character and lock status.
- `matches`: room, status, started/completed timestamps, config snapshot and result.
- `match_players`: match, user, character snapshot, correct/wrong/timeout counts, completion time, result.
- `match_questions`: match, sequence, question content snapshot/version and question metadata.
- `match_answers`: match, player, question sequence, selected option, correctness, response time, timeout flag, stun duration.
- `learning_reviews`: user, vocabulary item, source match/practice, review status and next review date.
- `audit_events`: sensitive administrative changes and moderation/security events, with restricted access.

## 8.2 Data model diagram

```mermaid
erDiagram
  USERS ||--o{ ROOM_MEMBERS : joins
  ROOMS ||--o{ ROOM_MEMBERS : contains
  ROOMS ||--o| MATCHES : creates
  MATCHES ||--o{ MATCH_PLAYERS : has
  USERS ||--o{ MATCH_PLAYERS : participates
  CHARACTERS ||--o{ MATCH_PLAYERS : selected
  MATCHES ||--o{ MATCH_QUESTIONS : snapshots
  MATCH_QUESTIONS ||--o{ MATCH_ANSWERS : answered
  USERS ||--o{ MATCH_ANSWERS : submits
  VOCABULARY_ITEMS ||--o{ LEARNING_REVIEWS : reviewed
  USERS ||--o{ LEARNING_REVIEWS : owns
  CHARACTERS ||--o{ CHARACTER_SKILLS : has
  TOPICS ||--o{ VOCABULARY_TOPIC_MAP : maps
  VOCABULARY_ITEMS ||--o{ VOCABULARY_TOPIC_MAP : tagged
```

## 8.3 Data integrity

- Use unique constraints for character code, room code hash, user identity and match/player pair.
- Ensure exactly two match players for 1v1 before battle starts.
- Ensure one accepted answer per player per question.
- Use transaction/atomic update for answer acceptance and score/streak updates.
- Use optimistic version or event sequence to reject stale duplicate requests.
- Snapshot vocabulary/question content at match creation.
- Keep correct answer key server-side; do not send all future answer keys to clients.
- Store all timestamps in UTC; localize display in the browser.

# 9. Battle State Machine

## 9.1 Match-level states

```mermaid
stateDiagram-v2
  [*] --> ROOM_WAITING
  ROOM_WAITING --> CHARACTER_SELECT: second player joined
  CHARACTER_SELECT --> READY_CHECK: both lock character
  READY_CHECK --> COUNTDOWN: config validated
  COUNTDOWN --> IN_PROGRESS: server start time
  IN_PROGRESS --> RESULT_PENDING: one player completed
  IN_PROGRESS --> RESOLVING: both completed
  RESULT_PENDING --> RESOLVING: other player completed
  RESOLVING --> COMPLETED: result persisted
  ROOM_WAITING --> CANCELLED: host cancels/expiry
  CHARACTER_SELECT --> CANCELLED: player leaves/expiry
  COMPLETED --> [*]
  CANCELLED --> [*]
```

## 9.2 Player-level states

```mermaid
stateDiagram-v2
  [*] --> WAITING_FOR_QUESTION
  WAITING_FOR_QUESTION --> ANSWERING: question opened
  ANSWERING --> ANSWER_CORRECT: correct
  ANSWERING --> STUNNED: wrong or timeout
  ANSWER_CORRECT --> WAITING_FOR_QUESTION: next question
  STUNNED --> WAITING_FOR_QUESTION: stun ended
  WAITING_FOR_QUESTION --> COMPLETED: all 15 answered
  COMPLETED --> WAITING_FOR_OPPONENT
  WAITING_FOR_OPPONENT --> MATCH_FINISHED: opponent completed
```

## 9.3 Server-side answer algorithm (pseudocode)

```text
submitAnswer(matchId, playerId, questionId, optionId, requestId):
  authenticate(playerId)
  match = loadActiveMatch(matchId)
  player = loadMatchPlayer(matchId, playerId)

  assert player belongs to match
  assert match.status == IN_PROGRESS
  assert player.status == ANSWERING
  assert questionId == player.currentQuestionId
  assert requestId has not already been processed
  assert serverNow <= player.questionDeadline

  result = compare optionId with server-side correct option

  transaction:
    persist answer exactly once
    if result == CORRECT:
      correctCount += 1
      correctStreak += 1
      if correctStreak == 3:
        emit ULTIMATE_ATTACK_EVENT
        correctStreak = 0
      else:
        emit BASIC_ATTACK_EVENT
      mark question complete
      open next question immediately (or mark player complete)
    else:
      wrongCount += 1
      correctStreak = 0
      player.status = STUNNED
      stunEndsAt = serverNow + 3000ms
      emit PLAYER_STUN_STARTED
      if this was question 15: completionTime = recordedAt - battleStart (ADR-012; stun not added)
      else: schedule next-question opening at stunEndsAt

  broadcast only allowed presentation/progress events
```

Timeout processing uses the server's question deadline and follows the same wrong-answer path. A timeout must be idempotent against a late answer. If answer and timeout race, only one can win the atomic state transition.

# 10. Realtime Protocol

## 10.1 Transport

Use authenticated WebSocket for match events. REST is appropriate for login/session, catalog, room creation, history and content management. Select STOMP only if it fits the existing Spring implementation; do not introduce it just because it is familiar.

## 10.2 Client-to-server commands

- `ROOM_JOIN`
- `ROOM_READY`
- `ROOM_CONFIG_UPDATE` (host only, before lock)
- `CHARACTER_LOCK_IN`
- `BATTLE_ANSWER_SUBMIT`
- `BATTLE_RECONNECT`
- `BATTLE_LEAVE` (subject to explicit leave/forfeit policy)

Every command must include a request ID/idempotency key where duplicate delivery is possible.

## 10.3 Server-to-client events

- `ROOM_STATE`
- `PLAYER_JOINED` / `PLAYER_LEFT`
- `CHARACTER_SELECTION_UPDATED`
- `BATTLE_COUNTDOWN`
- `BATTLE_STARTED`
- `QUESTION_STARTED`
- `ANSWER_RESULT` (private answer feedback plus safe public progress event)
- `PLAYER_PROGRESS_UPDATED`
- `PLAYER_STUN_STARTED`
- `PLAYER_STUN_ENDED`
- `BASIC_ATTACK_EVENT`
- `ULTIMATE_ATTACK_EVENT`
- `PLAYER_COMPLETED`
- `BATTLE_RESULT`
- `BATTLE_SNAPSHOT`

## 10.4 Event envelope

```json
{
  "eventId": "uuid",
  "eventType": "BASIC_ATTACK_EVENT",
  "matchId": "uuid",
  "sequence": 42,
  "serverTimestamp": "2026-01-01T12:00:00Z",
  "payload": {}
}
```

Use monotonically increasing per-match sequence numbers. Clients discard already-processed event IDs/sequences and request a snapshot if a sequence gap cannot be recovered.

## 10.5 Security

- Never trust client-supplied correctness, score, streak, stun end time, answer duration or winner.
- Use server timestamps and monotonic elapsed-time calculations.
- Rate-limit answer submissions and room-code attempts.
- Do not send answer keys for future questions.
- Authorize every command against authenticated user and room membership.
- Validate payload size/schema and reject unknown event types.
- Use TLS in production.
- Keep admin endpoints separate and role-protected.

# 11. API Surface (proposed)

REST endpoints are illustrative and must be aligned with existing project conventions.

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/characters` | Playable character catalog and safe manifests |
| GET | `/api/v1/vocabulary/topics` | Topic catalog |
| GET | `/api/v1/vocabulary/levels` | Difficulty/CEFR catalog |
| POST | `/api/v1/practice/sessions` | Start solo practice |
| POST | `/api/v1/rooms` | Create private room |
| POST | `/api/v1/rooms/join` | Join with room code |
| GET | `/api/v1/rooms/{roomId}` | Get room state |
| PATCH | `/api/v1/rooms/{roomId}/config` | Host updates pre-match config |
| POST | `/api/v1/rooms/{roomId}/ready` | Set ready state |
| POST | `/api/v1/matches/{matchId}/character` | Lock character selection |
| GET | `/api/v1/matches/{matchId}/result` | Retrieve result |
| GET | `/api/v1/me/reviews` | Retrieve vocabulary review list |

Answer submission should normally use authenticated WebSocket command during an active battle. If REST fallback is implemented, it must use the same domain application service and idempotency rules.

# 12. UX and Screen Inventory

1. Landing / onboarding.
2. Sign up / sign in.
3. Player profile and preferences.
4. Dashboard.
5. Solo practice setup.
6. Solo practice question screen.
7. Room create/join.
8. Room lobby and settings.
9. Character selection.
10. Battle preparation/countdown.
11. Battle arena + question UI.
12. Match result.
13. Vocabulary review.
14. Settings (sound, reduced motion, privacy).
15. Admin vocabulary management (internal).

## 12.1 Battle screen hierarchy

- Header: both players' nickname, character portrait and correct-count progress.
- Arena: two original characters, animation/VFX and non-blocking impact feedback.
- Question area: prompt, four answer choices, 12-second timer.
- Local status: current question, streak, Ultimate readiness, stun countdown.
- Opponent status: current progress/status only; do not reveal answer selection or correct answer before safe.
- Result overlay: only after server emits final result.

Mobile must use a deliberate responsive composition rather than scaling down desktop. The answer controls must remain large, reachable and visible while effects play.

# 13. Security, Privacy and Child Safety

The target includes users aged 10–18. This is a product-level constraint, not a later polish task.

- Conduct jurisdiction-specific legal review before public launch, especially for under-16 accounts, parental consent, online game licensing/classification, data protection and retention.
- Minimize personal data; prefer nickname and preset avatar.
- Do not collect precise location, school, contact list or public real identity unless a reviewed legal/product requirement exists.
- Do not enable free-form text chat or voice chat in MVP.
- Use invite codes with expiry, rate limits and unguessable entropy.
- Provide report/block/support mechanisms before open matchmaking.
- Keep moderation/admin access least-privilege and audited.
- Avoid manipulative monetization, loot boxes and pressure mechanics aimed at children.
- Provide accessible reduced-motion, mute and volume controls.
- Publish clear privacy, community and parent-facing explanations.
- Establish data deletion, incident response and breach escalation processes.

This section is an engineering/product checklist, not legal advice. Obtain qualified local legal review before launch.

# 14. Observability and Analytics

Collect only what is necessary and avoid invasive tracking.

Suggested product metrics:
- Practice sessions started/completed.
- Match creation/join/start/completion rate.
- Average correct answers and accuracy by topic/level.
- Vocabulary items frequently missed.
- Median answer time by question and difficulty.
- Reconnect rate and match abandonment.
- Client frame rate/error rate and asset load failures.
- Reduced-motion preference usage.

Do not create public leaderboards exposing sensitive child information. Use pseudonymous IDs and aggregated analytics.

# 15. Testing Strategy

## 15.1 Unit tests

- Question selection and 15-question snapshot.
- Correct/wrong/timeout evaluation.
- Streak and Ultimate trigger.
- Stun timing.
- Completion-time calculation.
- Winner/tie/draw calculation.
- Character/skill manifest validation.
- Room code expiry and host permissions.

## 15.2 Integration tests

- Two players join same room.
- Both receive same question IDs/order.
- Player A can progress while Player B is still answering.
- Wrong answer applies 3-second stun only to that player.
- Opponent hit reaction does not lock input.
- Ultimate triggers exactly on third consecutive correct answer and replaces Basic.
- Duplicate answer request does not score twice.
- Timeout racing with answer records exactly one outcome.
- First finisher waits; result only resolves when second finishes (unless approved disconnect policy).
- Reconnect restores authoritative progress without replaying score.

## 15.3 End-to-end tests

- Create room → join → configure → select characters → play 15 questions → result → review.
- Mobile viewport and keyboard-only navigation.
- Reduced-motion behavior.
- Asset missing/fallback behavior.
- Network loss/reconnect during question and stun.
- Accessibility checks for focus, contrast and labels.

## 15.4 Load and resilience

- Concurrent room creation/join.
- WebSocket connection churn.
- Event duplication and sequence gaps.
- Server restart during active matches.
- Database transaction conflicts for duplicate answers.
- Asset CDN failure and fallback.

# 16. Delivery Plan for a Small Team

Work in vertical slices. Do not build all UI, backend and animation in isolation for months before integrating.

## Phase 0 — Repository and product discovery
- Inspect existing repository, current docs, installed toolchain and deployment constraints.
- Confirm whether the proposed stack matches current project.
- Import GDD source documents and create an ADR for unresolved decisions.
- Produce architecture diagram, data model and implementation backlog.

## Phase 1 — Technical foundation
- Create app skeleton only after stack confirmation.
- Configure formatting, linting, tests, environment variables and CI.
- Implement health endpoint, database migration and basic auth/session boundary.
- Create shared API/event types.

> **Implementation order (ADR-014, accepted 2026-12-06):** the pure battle domain from Phase 4 (rules, scoring, streak, Ultimate, stun, timeout, completion time, tie-break, result) is built and unit-tested with mock question data immediately after the minimal backend skeleton, before Phase 2. Phase 2 then supplies real vocabulary to the already-tested battle engine. Phase contents are unchanged; only their order is.

## Phase 2 — Vocabulary and solo practice
- Vocabulary schema and seed content.
- Question selection and validation.
- Solo practice UI and review flow.
- Content QA for ambiguity and translation quality.

## Phase 3 — Private room and realtime foundation
- Room creation/join code.
- Presence/readiness/host configuration.
- Authenticated WebSocket and reconnect snapshot.
- Two-browser integration tests.

## Phase 4 — Battle vertical slice
- 15-question shared snapshot.
- Independent player progress and timers.
- Correct/wrong/timeout/stun/streak/Ultimate.
- Server result and tie-break.
- Minimal placeholder characters first.

## Phase 5 — Character and presentation pipeline
- Use original Character System v1.0 roster.
- Build one end-to-end character asset pipeline, then second.
- Character selection and lock-in.
- Animation/VFX/SFX manifests and fallback.
- Add remaining roster only after pipeline is repeatable.

## Phase 6 — Results, review, safety and polish
- Match result and vocabulary review.
- Reduced motion, responsive/mobile and accessibility.
- Privacy/security review and moderation/support baseline.
- Performance and reconnect testing.

## Phase 7 — Closed beta
- Invite-only cohort with consent/age flows reviewed.
- Measure retention, match completion, learning outcomes and technical errors.
- Fix confusing questions and unfair edge cases before public launch.

# 17. Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Real-time synchronization bugs | Incorrect result or unfair play | Server authority, sequence IDs, idempotency, integration tests |
| Client reveals future answers | Cheating | Send only current question; server retains answer key |
| Animation delays question flow | Poor usability | Separate gameplay and animation state machines |
| Asset pipeline too expensive | Delayed MVP | Two-character prototype, reusable manifests and effects |
| Ambiguous translations | Disputes | Editorial review, accepted meanings, question versioning |
| Children exposed to unsafe interaction | High safety risk | Private rooms, no free chat, report/block and legal review |
| Unapproved anime IP | Legal/launch risk | Use only original Akira/Yuna/Ren/Sora designs and owned/licensed assets |
| Stack mismatch | Rework | Inspect repository before choosing or migrating technology |
| Claude plugin unavailable | Workflow interruption | Detect actual connected tools; continue with local files and manual fallback |

# 18. Open Decisions / ADR Backlog

Do not invent answers. Record proposals and ask the owner when a decision changes scope or architecture.

Status of each ADR is tracked in [[ADR_INDEX|docs/adr/ADR_INDEX.md]].

- [[ADR-001-technology-stack|ADR-001]]: Confirm existing repository and final stack. — **Accepted 2026-12-06**
- [[ADR-002-authentication|ADR-002]]: Authentication provider and guest access policy. — **Accepted 2026-12-06: login name + password (no email) and Google sign-in (store only `sub`); guests may use solo practice, 1v1 requires sign-in; no account linking in MVP**
- [[ADR-003-disconnect-and-abandonment|ADR-003]]: Disconnect grace period, forfeit and abandonment result. — **Accepted 2026-12-07: the clock keeps running, missed questions time out under the normal rule, reconnect continues from the current question, no forfeit and no leave button in MVP**
- [[ADR-004-room-lifecycle|ADR-004]]: Room expiry, host transfer and rematch lifecycle. — **Accepted 2026-12-07: 6-char code, sign-in + profile required, host transfer, host can remove guest, expiry 15/30/10 min, rematch in same room**
- [[ADR-005-vocabulary-source|ADR-005]]: Final vocabulary source, editorial workflow and CEFR mapping. — **Accepted 2026-12-06: CEFR-J v1.5 headwords/levels + project-written Vietnamese meanings, CSV content with DRAFT/PUBLISHED review**
- ADR-006: Hosting, database provider, asset CDN and expected concurrent users.
- ADR-007: Whether public matchmaking is in MVP; default recommendation is private rooms only.
- ADR-008: Legal/guardian flow and online game regulatory classification.
- [[ADR-009-translation-direction|ADR-009]]: Whether question direction is selected by host or mixed within a set; current room config should explicitly store direction. — **Accepted 2026-12-06: one direction per room (EN_TO_VI or VI_TO_EN); Mixed after M5**
- [[ADR-010-question-timer-start|ADR-010]]: Whether the 12-second question timer starts simultaneously for both players or individually when each question opens; proposed behavior is per-player question-open timestamp, while both share question order. — **Accepted 2026-12-06: per-player; deadline = server question-open time + 12 000 ms**
- [[ADR-011-realtime-event-contract|ADR-011]]: Unified realtime event envelope/contract (reconciles SAD §10.4 with Character GDD §10.3). — **Accepted 2026-12-06: SAD envelope + `version`, `matchId`, ISO-8601 UTC timestamps, command `BATTLE_ANSWER_SUBMIT` with `requestId`**
- [[ADR-012-completion-time-end-point|ADR-012]]: Completion-time end point when question 15 is wrong/timeout. — **Accepted 2026-12-06**
- [[ADR-013-repository-and-vault-separation|ADR-013]]: Repository location, Git and separation from the Obsidian vault. — **Accepted 2026-12-06**
- [[ADR-014-implementation-order|ADR-014]]: Build the pure battle domain (M2) before the vocabulary system (M3). — **Accepted 2026-12-06**
- [[ADR-015-claude-tooling-policy|ADR-015]]: Claude plugin/skill usage policy. — **Accepted 2026-12-06**
- [[ADR-016-persistence-and-migrations|ADR-016]]: Persistence (Spring JDBC + Flyway on PostgreSQL, Testcontainers for integration tests). — **Accepted 2026-12-06**

# 19. Definition of Done

A feature is not done merely because it renders.

- Acceptance criteria are written and tested.
- Server is authoritative for business rules.
- API and WebSocket contracts are documented and versioned.
- Unit/integration/E2E tests pass.
- Loading, empty, error, reconnect and fallback states exist.
- Mobile and accessibility behavior is checked.
- No secrets or personal data are committed.
- Obsidian documentation links are updated.
- Claude must summarize changed files, commands run, tests passed/failed and known limitations.
- Owner approval is obtained for any GDD change or new product scope.

# Appendix A — Original Character System Reference

Use the original Character System v1.0 only:

- **Akira — Flame Striker:** Blazing Slash / Phoenix Burst.
- **Yuna — Frost Mage:** Frost Needle / Crystal Blizzard.
- **Ren — Wind Phantom:** Gale Dash / Tempest Spiral.
- **Sora — Light Guardian:** Lumen Shot / Stellar Nova.

Their element/archetype is visual classification only. No elemental counter, damage stat, HP advantage or paid power is allowed.

# Appendix B — Glossary

| Term | Meaning |
|---|---|
| Correct streak | Consecutive correct answers for one player |
| Basic Attack | Character presentation triggered by a correct answer unless Ultimate fires |
| Ultimate | Presentation triggered by the third correct answer in a streak |
| Stun | Three-second input lock after wrong/timeout |
| Hit Reaction | Visual-only reaction when opponent's attack event is shown |
| Completion time | Server-measured elapsed time from match start to player's final accepted answer |
| Question snapshot | Immutable question/options version used in a match |
| Server authority | Backend owns answer validation, score, timers and result |
| Manifest | Whitelisted mapping from stable IDs to client assets |
