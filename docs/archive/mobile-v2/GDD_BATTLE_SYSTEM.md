# VOCAB ARENA — GAME DESIGN DOCUMENT
# BATTLE SYSTEM v2.0 — MOBILE APP

| Metadata | Value |
|---|---|
| Document ID | VA-GDD-BATTLE-002 |
| Version | 2.0 |
| Status | Proposed mobile baseline; preserve approved rules unless stated |
| Product | Vocab Arena |
| Primary client | Flutter mobile app |
| Battle renderer | Flame 2D embedded in Flutter |
| Backend authority | Java Spring Boot |
| Realtime transport | Authenticated WebSocket |
| Target audience | 10–18 |
| Related documents | `SYSTEM_SPECIFICATION_MOBILE_v2.0.md`, `GDD_CHARACTER_SYSTEM.md`, `SYSTEM_ANALYSIS_AND_DESIGN.md` |

> **Source precedence:** This document carries forward the approved 1v1 rules from Battle System v1.0 and extends them for the mobile product. The mobile product requirements add Guest Solo Practice, Flashcards, 2v2, and teacher-managed content packs. This document only specifies multiplayer battle behavior. It does not replace the Solo Practice or Flashcard specifications.
>
> **Character source restriction:** Use the original character roster from Character System v1.0 only: Akira, Yuna, Ren and Sora. Do not use Anime Crossover Character System v1.1 or third-party anime characters/assets.

---

# 1. Product Intent

## 1.1 Core concept

Vocab Arena turns English vocabulary multiple-choice questions into an anime-style mobile battle. Players answer questions about the correct meaning of English or Vietnamese vocabulary. Every correct answer triggers the selected character's attack animation and skill effects. A wrong answer or timeout causes a three-second stun for that player.

The result is determined by learning performance:
- 1v1: the player with more correct answers wins.
- 2v2: the team with more combined correct answers wins.

Answer speed affects battle pacing and is used only as a tie-breaker when the primary score is equal. Speed never adds a correct answer or overrides a higher correct-answer score.

## 1.2 Mobile battle experience goals

- Make the battle feel like a polished anime game while keeping the learning question as the main interaction.
- Make all answer options reachable and readable on a touchscreen.
- Keep quiz progression independent from character animation.
- Support both solo-character presentation in 1v1 and a four-player/four-character presentation in 2v2.
- Keep battle fairness independent of character identity, rarity, cosmetic ownership, device performance and animation length.
- Keep the battle suitable for ages 10–18: no gore, graphic injury, humiliating defeat screens or excessive flashing.

## 1.3 Modes in scope

| Mode | Players | Question count | Primary score |
|---|---:|---:|---|
| 1v1 Private Battle | 2 | 15 per player | Individual correct answers |
| 2v2 Private Team Battle | 4 | 20 per player | Sum of two teammates' correct answers |

Both modes use:
- One shared question set and order for all players in the same match.
- Independent answer progress for each player.
- Four multiple-choice options per question.
- A maximum of 12 seconds per question by default.
- One accepted answer per player per question.
- Correct-answer attack trigger.
- Ultimate on the third consecutive correct answer.
- Three-second stun after wrong answer or timeout.
- Server-authoritative state and results.

Public random matchmaking, tournaments and spectator mode are outside the initial release scope.

---

# 2. Battle Rules — Shared Rules

## 2.1 Question presentation

- Each question displays a vocabulary prompt and four selectable options.
- Supported directions:
  - English → Vietnamese.
  - Vietnamese → English.
  - Mixed, only when the selected content pack supports both directions.
- Question content must have one unambiguous correct option for the displayed context.
- The server determines the question set and order.
- Each player may see a different order of the four options, but the semantic question and correct meaning are identical.
- The correct answer key is never sent for future questions.
- An answer can be submitted once only for a player/question pair.

## 2.2 Time limit

| Rule | Default |
|---|---:|
| Maximum response time | 12 seconds per question |
| Wrong-answer stun | 3 seconds |
| Timeout result | Same learning/score treatment as wrong answer |
| Timer authority | Server |
| Client countdown | Display only |

The 12-second limit is a default starting value. It may be calibrated by topic/difficulty in a future approved configuration, but must be frozen before a match begins. It cannot be changed mid-match.

The server is authoritative for the start and deadline of each player's current question. Client device clock changes must not affect the result.

## 2.3 Correct answer

When the server validates a correct answer:
1. Record the answer exactly once.
2. Increase that player's `correctCount` by 1.
3. Increase that player's `correctStreak` by 1.
4. If the streak is below 3, emit one `BASIC_ATTACK_EVENT`.
5. If the streak reaches 3, emit one `ULTIMATE_ATTACK_EVENT` instead of Basic and reset the streak to 0.
6. Close the current question for that player.
7. Open the next question for that player immediately according to server progression; do not wait for the animation to end.

A single correct answer can produce only one attack event.

## 2.4 Wrong answer

When the server validates an incorrect answer:
1. Record the answer exactly once.
2. Increase `wrongCount` by 1.
3. Do not increase `correctCount`.
4. Reset that player's `correctStreak` to 0.
5. Do not emit Basic or Ultimate.
6. Emit `PLAYER_STUN_STARTED` for that player.
7. Lock that player's answer input for 3 seconds.
8. After stun expires, open the next question.
9. Reveal the correct meaning/answer as learning feedback, without revealing future answers.

The stun only affects the player who answered incorrectly. It must not pause the opponent or the other team.

## 2.5 Timeout

If the player does not submit a valid answer before the server deadline:
- Record one timeout.
- Treat it as incorrect for score and streak.
- Reset the player's correct streak.
- Apply a 3-second stun.
- Reveal the correct answer after the current question is closed.
- Open the next question after the stun ends, unless it was the final question.

If an answer request and timeout scheduler race, the server must perform one atomic state transition. There must never be both an accepted answer and a timeout record for the same player/question.

## 2.6 Stun and input lock

- Stun is a gameplay state owned by the server.
- The mobile app displays a remaining-time indicator and the character's stun presentation.
- Answer submissions during stun are rejected.
- The local animation is not the timer authority.
- The `PLAYER_STUN_ENDED` server event or a refreshed authoritative snapshot releases the input lock.
- A visual hit reaction from an opponent never applies stun or changes input availability.

## 2.7 Combo and Ultimate

Each player has an independent `correctStreak`.

| Consecutive result | Skill |
|---|---|
| Correct #1 | Basic |
| Correct #2 | Basic |
| Correct #3 | Ultimate replaces Basic; reset streak to 0 |
| Correct #4 | Basic |
| Wrong/timeout at any point | No attack; reset streak; stun 3s |

The streak is never shared between teammates. A teammate's correct answer cannot complete another player's Ultimate.

---

# 3. 1v1 Battle — Rules Preserved from v1.0

## 3.1 Match configuration

| Attribute | 1v1 value |
|---|---|
| Players | 2 |
| Teams | No teams |
| Questions per player | 15 |
| Question set | Same 15 questions and order for both players |
| Options | 4 |
| Timer | 12 seconds per question by default |
| Correct | +1 individual correct |
| Wrong/timeout | 0; reset streak; stun 3 seconds |
| Ultimate | Third consecutive correct answer |
| Winner | Higher `correctCount` |
| Tie-break | Lower `completionTimeMs` |
| Exact tie | Draw |

## 3.2 Independent progress

- Both players receive the same 15 questions in the same order.
- Each player has their own `currentQuestionIndex`, deadline, answer state, correct count, wrong count, timeout count, streak and stun state.
- A fast player can reach question 9 while the opponent is on question 6.
- A player never waits for the opponent to answer before progressing.
- A player who finishes all 15 questions enters `WAITING_FOR_OPPONENT`.
- A completed player cannot submit question 16, attack again or change the completed result.
- The match resolves when both players complete, except for a separately approved disconnect/forfeit policy.

## 3.3 1v1 scoring and tie-break

Primary comparison:
1. Higher `correctCount` wins.
2. If equal, lower server-recorded `completionTimeMs` wins.
3. If equal, the match is a draw.

`completionTimeMs` is measured from the authoritative match-start timestamp to the server's authoritative resolution timestamp for the player's final question.

### Final-question stun clarification

The product owner has confirmed:
- If question 15 is answered incorrectly, completion time is fixed when the server records the incorrect result for question 15.
- If question 15 times out, completion time is fixed when the server adjudicates the timeout for question 15.
- The post-result three-second stun on the final question is not added to completion time because there is no next question to unlock.
- Stuns on questions 1–14 occur before completion and are naturally included in elapsed completion time.

This clarification overrides the broad wording in the older v1.0 document that says completion time includes stun. Update the legacy source document/ADR to match this rule before implementation sign-off.

---

# 4. 2v2 Battle — New Mobile Mode

## 4.1 Match configuration

| Attribute | 2v2 value |
|---|---|
| Players | 4 |
| Teams | 2 teams of 2 |
| Questions per player | **20** |
| Shared question set | Same 20 questions and order for all four players |
| Total individual answer opportunities | 80 |
| Team maximum score | 40 |
| Options | 4 per question |
| Timer | 12 seconds per question by default |
| Correct | +1 to the answering player's team |
| Wrong/timeout | 0; reset that player's streak; stun that player for 3 seconds |
| Ultimate | Third consecutive correct answer by that player |
| Winner | Higher team `correctCount` total |

**Critical rule:** 2v2 means **20 questions for every individual player**. The two teammates do not split a 20-question set. Each of the four players answers all 20 questions independently. The match therefore has 4 × 20 = 80 individual answer opportunities and a maximum of 40 correct answers per team.

## 4.2 Question set and progress

- The server creates one immutable 20-question set for the match.
- All four players receive the same question content and order.
- Each player has their own answer deadline, current question index, score, streak and stun state.
- One player may be on question 15 while another is on question 10.
- No player must wait for teammates or opponents to answer.
- One player's wrong answer does not pause or penalize another player.
- When a player finishes all 20 questions, that player enters `WAITING_FOR_TEAM_AND_OPPONENTS`.
- A completed player cannot answer again or trigger additional skills.
- The match resolves only after all four players finish, unless a future approved disconnect/forfeit policy resolves it earlier.

## 4.3 Team scoring

Let:
- `A1` = Team A player 1 correct count.
- `A2` = Team A player 2 correct count.
- `B1` = Team B player 1 correct count.
- `B2` = Team B player 2 correct count.

Then:
- `teamAScore = A1 + A2`, maximum 40.
- `teamBScore = B1 + B2`, maximum 40.

A wrong answer or timeout contributes 0 to the team score. No negative points are applied.

Team score must be computed by the server from accepted answer records. Clients may display a provisional total, but the final result is always server-authoritative.

## 4.4 2v2 winner

1. Compare `teamAScore` and `teamBScore`.
2. The team with the higher total correct count wins.
3. If team scores are equal, a team completion-time tie-break may be used only after the owner approves the policy.
4. If tie-break values are exactly equal, result is a draw.

### Proposed team completion-time tie-break — approval required

Recommended definition:
`teamCompletionTimeMs = max(member1.completionTimeMs, member2.completionTimeMs)`

Rationale: the team is considered complete only when its slower teammate finishes. This mirrors the two-person team unit.

Alternatives:
- Sum of both teammate completion times.
- Average of both teammate completion times.

This GDD does not mark the recommended `max()` rule as approved. It remains an open product decision.

## 4.5 2v2 team assignment — approval required

The system must place exactly two players in each team. Candidate approaches:
- Host assigns the two teams in the lobby.
- Server auto-balances players in join order.
- Host selects team slots and players confirm.

Recommended initial approach: host assigns players to Team A/Team B in the private lobby, with the server enforcing two slots per team. The owner must approve before implementation.

## 4.6 2v2 attack presentation target — approval required

Each correct answer triggers the answering player's character attack presentation. The attack is aimed visually at an opposing character. The target choice must not:
- Remove points.
- Change a target player's question timer.
- Apply stun or any other gameplay penalty.
- Change the team score or winner.
- Prevent a target player from answering.

Recommended default: deterministic round-robin targeting among the two opposing character lanes, managed by the server or derived from authoritative event sequence. This is only a presentation rule and requires owner approval.

---

# 5. Room and Lobby Flow

## 5.1 Access control

- Guest users may not create or join a battle room.
- A registered and eligible user is required for private multiplayer.
- The host creates a room and receives a unique room code.
- Another user must enter the exact valid room code to join.
- Room codes expire and are rate-limited against guessing.
- Public random matchmaking is out of initial scope.

## 5.2 Create room

Host selects:
1. Mode: 1v1 or 2v2.
2. Vocabulary content pack/topic.
3. Difficulty/CEFR range.
4. Direction: EN→VI, VI→EN or Mixed when supported.
5. Optional question timer preset if enabled by the published room policy; default is 12 seconds.
6. The app shows room code and share action.

The question count is mode-defined:
- 1v1: 15.
- 2v2: 20.

The host cannot manually reduce or increase the question count in a standard competitive room.

## 5.3 Join room

- Guest is asked to sign in or complete the required account eligibility flow.
- User enters room code.
- Server validates code, expiry, capacity, mode and account eligibility.
- 1v1 room capacity is two.
- 2v2 room capacity is four.
- A room in battle state cannot accept additional members.

## 5.4 Lobby and readiness

### 1v1 lobby
- Two player slots.
- Selected character preview.
- Host room configuration.
- Ready and Lock In states.

### 2v2 lobby
- Four player slots grouped into two teams.
- Team assignment controls only if approved.
- Each player independently selects a character.
- All four must lock character and ready before start.
- Character duplicates/mirror matches are permitted under Character System v2.0.

## 5.5 Character lock

- Character is selected before battle.
- Server validates `characterId` against the playable catalog.
- Server snapshots selected `characterId` for the match.
- Character cannot be changed after match start.
- Character choice does not affect score or timing.

---

# 6. Mobile Battle UX

## 6.1 Main UI components

- Match header: mode, room/match status and connection state.
- Player/team panels: nickname, character portrait, correct count and progress.
- Battle arena: character rendering and skill presentation.
- Question panel: prompt, four answer options and local 12-second timer.
- Streak indicator: current correct streak and Ultimate readiness.
- Stun indicator: remaining server-authoritative stun duration.
- Opponent/team status: progress and ready/completed state, not answer keys.
- Result overlay: winner/draw, score and learning summary.

## 6.2 1v1 mobile layout

Recommended:
- Two character lanes at opposite sides of the arena.
- Local player identity and score always visible.
- Opponent score/progress visible without exposing answer.
- Question and answers occupy a stable, high-contrast touch region.
- Attack animation uses the arena region and never covers the answer controls.

## 6.3 2v2 mobile layout

Four characters and four progress tracks must be shown without making the question unreadable.

Recommended composition:
- Team A and Team B panels clearly separated.
- Four compact character portraits/lanes in the arena.
- Individual correct count and question progress available for each player.
- Team totals shown as the primary score.
- Local player's question and answer controls remain dominant.
- Teammate/opponent status is compact; do not show private answer choices.
- Targeted attack VFX must not obscure the local answer controls.

## 6.4 Orientation

The Mobile Specification proposes portrait for practice and flashcards. Battle orientation is still an open decision.

Recommended:
- Prototype both layouts.
- Evaluate landscape for 2v2 because four character lanes require more horizontal space.
- Keep a portrait-compatible fallback or deliberately lock orientation only after usability tests and owner approval.
- Handle safe areas, notches, system bars, orientation changes and background/resume.

## 6.5 Accessibility and age-appropriate presentation

- Reduced Motion reduces camera shake, screen flash, zoom and particle density.
- Mute/music/SFX settings are independent.
- Do not use color alone to communicate correct/wrong/team state.
- Touch targets must be large enough for mobile use.
- Support text scaling and screen readers for question controls.
- Avoid graphic violence, blood, sexualized art and humiliating defeat content.
- Animation must not force the player to watch before answering the next question.

---

# 7. Battle State Model

## 7.1 Match-level states

```text
ROOM_WAITING
  -> LOBBY
  -> CHARACTER_SELECT
  -> READY_CHECK
  -> COUNTDOWN
  -> IN_PROGRESS
  -> RESULT_PENDING (one or more players finished)
  -> RESOLVING
  -> COMPLETED
```

Terminal alternatives:
- `CANCELLED` before battle start.
- `ABANDONED` or `FORFEIT` only after disconnect policy is approved.
- `ERROR_RECOVERY` where a server-side recoverable failure requires restoring a snapshot.

## 7.2 Player-level states

```text
WAITING_FOR_QUESTION
  -> ANSWERING
  -> ANSWER_CORRECT
  -> WAITING_FOR_QUESTION

ANSWERING
  -> STUNNED (wrong or timeout)
  -> WAITING_FOR_QUESTION after 3 seconds

WAITING_FOR_QUESTION
  -> COMPLETED after all 15 (1v1) or 20 (2v2) questions

COMPLETED
  -> WAITING_FOR_OPPONENTS / WAITING_FOR_TEAM
  -> MATCH_FINISHED after all required players complete and result resolves
```

Each player state is independent. Team state aggregates team members but must not prevent the other member from answering.

## 7.3 Battle state vs animation state

The authoritative Battle State Machine is on the server. Each mobile client has a separate presentation state machine inside the Flame scene.

- Server states decide when a question is open, closed, stunned or completed.
- Flutter owns the question UI, touch input, app lifecycle and navigation.
- Flame renders characters, arena, animation, VFX and non-authoritative hit presentation.
- Animation completion never controls server progress.
- If a Flame animation is delayed or skipped, the player can continue answering according to server state.

---

# 8. Server Authority and Realtime Synchronization

## 8.1 Server-owned fields

- Question set and order.
- Correct answer key.
- Per-player question index and deadline.
- Correct/wrong/timeout counts.
- Correct streak and Ultimate trigger.
- Stun start/end.
- Completion time.
- 1v1/2v2 team score and result.
- Room membership, team assignment and character lock.
- Event ordering and reconnect snapshot.

Client never supplies trusted `correct=true`, score, streak, stun end time, team score or winner.

## 8.2 Answer command

Suggested request:

```json
{
  "requestId": "uuid",
  "matchId": "uuid",
  "questionId": "uuid",
  "selectedOptionId": "option-uuid"
}
```

The authenticated user identity comes from the server session, not a client-supplied player ID.

Server validation:
1. User is authenticated and a member of the match.
2. Match is `IN_PROGRESS`.
3. Player is `ANSWERING`.
4. Question ID is the player's current open question.
5. No answer has already been accepted for this player/question.
6. Server time is inside the accepted deadline window.
7. Player is not stunned or completed.
8. Option ID belongs to the current question.

## 8.3 Realtime event envelope

```json
{
  "eventId": "uuid",
  "eventType": "BASIC_ATTACK_EVENT",
  "matchId": "uuid",
  "sequence": 42,
  "serverTimestamp": "2026-12-10T10:00:00Z",
  "payload": {}
}
```

Every event has:
- Unique `eventId`.
- Stable match ID.
- Monotonically increasing sequence number within its defined stream.
- Server timestamp.
- Typed payload.

Clients deduplicate events and request a snapshot if an unrecoverable sequence gap is detected.

## 8.4 Commands

- `ROOM_JOIN`
- `ROOM_READY`
- `TEAM_ASSIGN` (only if host assignment is approved)
- `ROOM_CONFIG_UPDATE` (host-only, before start)
- `CHARACTER_LOCK_IN`
- `BATTLE_ANSWER_SUBMIT`
- `BATTLE_RECONNECT`
- `BATTLE_LEAVE` (forfeit behavior requires approval)

## 8.5 Server-to-client events

- `ROOM_STATE`
- `PLAYER_JOINED`
- `PLAYER_LEFT`
- `TEAM_ASSIGNMENT_UPDATED`
- `CHARACTER_SELECTION_UPDATED`
- `BATTLE_COUNTDOWN`
- `BATTLE_STARTED`
- `QUESTION_STARTED`
- `ANSWER_RESULT`
- `PLAYER_PROGRESS_UPDATED`
- `TEAM_PROGRESS_UPDATED`
- `PLAYER_STUN_STARTED`
- `PLAYER_STUN_ENDED`
- `BASIC_ATTACK_EVENT`
- `ULTIMATE_ATTACK_EVENT`
- `PLAYER_COMPLETED`
- `BATTLE_RESULT`
- `BATTLE_SNAPSHOT`

For 2v2, events must identify the source player and team, plus an optional presentation target. A target field must never carry gameplay effects.

## 8.6 Reconnect

- On reconnect, authenticate and verify match membership.
- Server sends authoritative `BATTLE_SNAPSHOT`.
- Snapshot contains mode, team assignment, character snapshots, each player's question index, progress, current deadline/stun, completed state and sequence number.
- Do not replay old attack events as if they were new attacks unless the client explicitly requests a safe visual history.
- Reconnect must not duplicate score, trigger Ultimate twice or reset stun.

---

# 9. Match Result Data

## 9.1 Per-player statistics

- `playerId`
- `teamId` (nullable for 1v1)
- `characterId`
- `questionsTotal` (15 or 20)
- `correctCount`
- `wrongCount`
- `timeoutCount`
- `completionTimeMs`
- `averageAnswerTimeMs`
- `longestCorrectStreak`
- `ultimateCount`
- `completedAt`

## 9.2 1v1 match result

- `mode = ONE_VS_ONE`
- two player result records
- correct counts and completion times
- winner player ID or draw result
- immutable question/answer snapshots

## 9.3 2v2 match result

- `mode = TWO_VS_TWO`
- four player result records
- two team result records
- per-team score, maximum 40
- team assignment snapshot
- team completion-time value if approved
- winner team ID or draw result

## 9.4 Learning summary

For each player:
- Correct / wrong / timeout.
- Accuracy percentage.
- Average response time.
- Vocabulary items missed.
- Suggested flashcard/review list.
- Number of Basic and Ultimate presentations.

Team result must not hide individual learning performance. Each player gets their own review list.

---

# 10. Mobile Client Responsibilities — Flutter and Flame

## 10.1 Flutter layer

Flutter owns:
- App navigation and lifecycle.
- Authentication and guest restrictions.
- Room create/join/lobby screens.
- Team panels and character selection controls.
- Question prompt and four answer controls.
- Timer and stun countdown presentation.
- Accessibility, text scaling, reduced motion and settings.
- Match summary and review navigation.
- Network state and reconnect flow.

## 10.2 Flame layer

Flame owns:
- Battle arena scene.
- Character entities and positioning.
- Sprite/skeletal animation playback.
- Animation state transitions.
- VFX/particles and impact presentation.
- SFX playback and mixing hooks.
- Safe camera movement and screen effects.
- Asset preload/dispose and fallback rendering.

Flame does not own:
- Correct answer evaluation.
- Question timer authority.
- Score or team score.
- Stun authority.
- Ultimate trigger calculation.
- Winner determination.

## 10.3 Flutter–Flame bridge

Use typed presentation commands/events:
- `BattlePresentationStarted`
- `CharacterIntroRequested`
- `BasicAttackRequested`
- `UltimateRequested`
- `StunPresentationRequested`
- `HitReactionRequested`
- `BattleResultPresentationRequested`
- `ReducedMotionChanged`
- `AudioSettingsChanged`

The bridge must not carry secret answer keys or allow Flame to mutate match state.

---

# 11. Matchmaking, Disconnect and Edge Policies

## 11.1 Private-only rooms

Initial multiplayer is private room code only. No global queue or random match search.

## 11.2 Disconnect policy — open decision

This GDD does not silently decide whether a disconnected player:
- gets a reconnect grace period,
- forfeits after timeout,
- causes match cancellation,
- or results in a draw.

A separate ADR must define grace period, room cleanup, result handling and exploit prevention before enabling production multiplayer.

## 11.3 Host leave

Host leave before battle:
- room may be transferred to another member or cancelled; final policy requires ADR.
Host leave during battle:
- host role must not give power over match scoring; battle continues from server state if possible.

## 11.4 App background/resume

- Server timer continues independently of mobile app foreground state.
- Returning from background must refresh authoritative snapshot.
- If answer deadline passed while backgrounded, server records timeout.
- OS suspension must not pause the opponent or extend the deadline.
- Avoid relying on client timers for adjudication.

---

# 12. Acceptance Criteria

## 12.1 Shared

1. A server-created match has immutable question set and order.
2. Every question has exactly four options and one valid correct answer in context.
3. Each player answers independently.
4. A correct answer adds exactly one to that player's correct count.
5. Third consecutive correct answer triggers exactly one Ultimate instead of Basic.
6. Wrong/timeout gives zero, resets that player's streak and applies a 3-second stun.
7. Answer during stun is rejected by server.
8. The opponent/team is not penalized by another player's wrong answer.
9. Animation does not block the question flow.
10. Server is the sole authority for result.

## 12.2 1v1

1. Exactly 2 players.
2. Each receives the same 15 questions in the same order.
3. Higher correct count wins.
4. Equal correct count uses lower completion time; exact tie is draw.
5. A completed player cannot answer further questions.
6. Final-question wrong/timeout completion-time clarification is respected.

## 12.3 2v2

1. Exactly 4 players split into two teams of 2.
2. Each of the four players receives the same 20 questions and order.
3. Each player answers all 20 questions independently.
4. Team maximum score is 40.
5. Correct answers from either teammate add to that team's score.
6. Wrong/timeout applies stun only to the player who made the mistake.
7. Each player's streak and Ultimate are independent.
8. Team result is based on aggregate correct count.
9. Tie-break behavior follows the approved ADR; no implementation may invent a different rule.
10. Reconnect restores all four player progress tracks and team score without duplication.

## 12.4 Mobile

1. Battle UI is usable on supported mobile viewport/orientation.
2. Answer controls remain visible while animations play.
3. Reduced Motion reduces major motion and flash effects.
4. Audio can be muted independently.
5. App background/resume cannot alter server result.
6. Flame asset failure has a fallback and does not crash the match.

---

# 13. QA Scenarios to Preserve

At minimum, run:
- 1v1 all-correct, all-wrong and mixed sequences.
- 2v2 team totals 40–0, 21–19, 20–20.
- Four players progressing at different speeds.
- One teammate completes while the other remains in question 12/20.
- One player times out while all others answer correctly.
- Ultimate streak for each of four players in 2v2.
- Duplicate answer, answer-vs-timeout race and stale question submission.
- Disconnect/reconnect during answer, stun and waiting-for-opponents.
- Mobile app backgrounds during a live question.
- Character animation missing, delayed, duplicated or arriving out of order.
- Reduced Motion and muted audio.
- Final question answered wrong/timed out; verify no extra 3 seconds is added to completion time.
- Team tie with equal correct count; verify approved tie-break.

The existing QA edge-case catalog must be extended with 2v2-specific cases, especially 20 questions per player and team score maximum 40.

---

# 14. Out of Scope

- HP/KO victory.
- Damage, attack speed, rarity or element counters that alter outcome.
- 2v2 question sharing where teammates split only 10 questions each.
- 20 questions total for the entire 2v2 team.
- Open chat or voice chat.
- Public random matchmaking.
- Spectator mode/tournaments.
- Gacha or paid competitive advantage.
- Third-party anime IP/characters.
- Skill animations that block quiz input or alter scoring.

---

# 15. Open Decisions and Required ADRs

| ID | Decision | Current status |
|---|---|---|
| BTL-ADR-01 | 2v2 team assignment: host assigns or auto-balance | Open; recommend host assignment |
| BTL-ADR-02 | 2v2 tie-break: max/slowest member, sum or average completion time | Open; recommend max/slowest member |
| BTL-ADR-03 | 2v2 attack target selection | Open; recommend deterministic round-robin cosmetic target |
| BTL-ADR-04 | Disconnect grace period, forfeit and abandonment | Open |
| BTL-ADR-05 | Battle orientation: portrait, landscape or adaptive | Open; prototype both, evaluate landscape for 2v2 |
| BTL-ADR-06 | Deadline equality and answer-vs-timeout timestamp boundary | Open; implement atomic server rule |
| BTL-ADR-07 | Content selection/fallback when fewer than 15/20 valid questions exist | Open; recommend block match start rather than silently repeat questions |
| BTL-ADR-08 | Whether timer presets vary by difficulty/content pack | Open; default 12 seconds, freeze config at match start |

---

# 16. Version History

| Version | Change |
|---|---|
| 1.0 | Approved 1v1 browser-oriented battle design: 15 questions/player, independent progress, 12-second default, 3-second stun, Basic/Ultimate, correct-count winner. |
| 2.0 | Rewritten for Flutter mobile + Flame presentation; preserves 1v1; adds private 2v2 with 20 questions per player, 4 independent progress tracks and team score maximum 40; adds mobile lifecycle, team UX, mobile realtime and open ADRs. |

**End of GDD — Battle System v2.0.**
