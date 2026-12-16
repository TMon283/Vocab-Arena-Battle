# VOCAB ARENA — MOBILE SYSTEM SPECIFICATION
## Product Requirements, System Analysis, Technical Design and Module Breakdown

| Field | Value |
|---|---|
| Document ID | VA-MOBILE-SPEC-002 |
| Version | 2.0 |
| Status | Proposed baseline — owner review required |
| Product | Vocab Arena |
| Learner platforms | Android first; architecture prepared for iOS |
| Learner audience | Ages 10–18 |
| Other roles | Teachers, English centers, content reviewers and platform admins |
| Mobile app | Flutter + Flame (proposed) |
| Backend | Java Spring Boot + Gradle Kotlin DSL (proposed) |
| Database | PostgreSQL |
| Realtime | Authenticated WebSocket |
| Teacher/content portal | Next.js web portal (internal/business-facing, not the learner product) |

> **Important source rule:** Character design must use the original `VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v1.0.md` only (Akira, Yuna, Ren, Sora). Do not use `VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v1.1_ANIME_CROSSOVER.md`, and do not implement third-party anime characters or assets. Existing Battle System v1.0 remains the source for 1v1 unless explicitly extended below.

---

# 1. Executive Summary

Vocab Arena is a mobile English vocabulary learning application for learners aged 10–18. It combines four core product systems:

1. **Solo Practice:** guest users can open the app and practice vocabulary without registering. Guest users do not select characters and cannot enter multiplayer. Local progress is stored on the device.
2. **Flashcard Learning:** users study English/Vietnamese vocabulary cards and review them over time using a spaced-review schedule. Guest flashcard progress is local; registered users can synchronize progress to their account.
3. **Private Multiplayer Battle:** authenticated and eligible users create or join a private room by entering its unique code. The app supports 1v1 and 2v2. Players select one of the original characters before the match. A correct answer triggers the selected character's attack animation; wrong answers/timeouts apply a three-second stun.
4. **Teacher / English-Center Content Management:** teachers and authorized center staff upload source documents. An LLM-assisted pipeline extracts and formats content into canonical vocabulary/question records. AI output remains a draft; a teacher/reviewer must validate and approve it before publication.

The learner-facing product is a mobile app. A small web portal may be retained for teachers, center content managers and platform administrators because bulk document upload, review, correction and publication are desktop-oriented workflows. This portal does not change the product's mobile-first direction.

# 2. Product Goals, Positioning and Success Metrics

## 2.1 Product vision

**Learn words. Play battles. Remember longer.**

Make English vocabulary practice enjoyable and repeatable through solo learning, flashcards and anime-inspired private team/duel battles.

## 2.2 Product goals

- Deliver immediate value before sign-up through Guest Solo Practice.
- Make flashcard review a repeatable learning behavior.
- Let friends/classmates compete without exposing rooms publicly.
- Support 1v1 and 2v2 using server-authoritative scoring.
- Let teachers and English centers update their own teaching content safely.
- Reduce manual content formatting through LLM assistance without allowing unreviewed AI output to reach learners.
- Build a maintainable Android-first app for a small team.
- Design for users aged 10–18, including privacy, parental/guardian requirements, accessibility and age-appropriate presentation.

## 2.3 Success metrics

| Area | Metric | Definition |
|---|---|---|
| Guest activation | First practice start rate | App opens that begin a guest practice session |
| Practice | Session completion | Completed / started practice sessions |
| Flashcards | Weekly review-active users | Users who complete a review session within a week |
| Learning | Delayed recall accuracy | Accuracy on cards reviewed after a scheduled delay |
| Multiplayer | Room join conversion | Successful joins / room invitations or joins attempted |
| Multiplayer | Match completion | Matches where all expected players finish or approved resolution occurs |
| Team play | 2v2 completion | 2v2 rooms that reach a valid result |
| Content operations | Teacher import time | Time from upload to approved content pack |
| Content quality | AI draft correction rate | Percentage of AI-generated fields changed by reviewer |
| Reliability | Authoritative result consistency | Result stored by server equals result shown to every client |
| Safety | Unresolved high-severity incidents | Must be zero at release gate |

Do not optimize engagement through manipulative streak pressure, forced invitations, excessive notifications or shame-based learning messages.

# 3. Product Scope and Priorities

## 3.1 Core systems

| ID | System | First release scope |
|---|---|---|
| SYS-01 | Guest Solo Practice | Required |
| SYS-02 | Flashcards and Review | Required |
| SYS-03 | Accounts and Profiles | Required for multiplayer |
| SYS-04 | Private Room and Lobby | Required |
| SYS-05 | 1v1 Battle | Required |
| SYS-06 | 2v2 Battle | Required for the revised product scope; implement after 1v1 is stable |
| SYS-07 | Character Select and 2D Battle Presentation | Required for multiplayer |
| SYS-08 | Vocabulary and Question Bank | Required |
| SYS-09 | Teacher / Center Portal | Required for controlled content updates |
| SYS-10 | LLM Document Import | Required as an assisted workflow; publication always needs human approval |
| SYS-11 | Admin, Safety and Moderation | Minimum required controls for release |
| SYS-12 | Analytics and Operations | Required before public release |

## 3.2 Out of scope for initial release

- Public random matchmaking.
- Open text chat, direct messages or voice chat.
- Public social feed or open user discovery.
- Ranked seasons, tournaments, guilds and spectator mode.
- Gacha/loot boxes, paid character power or stat advantage.
- HP/KO-based match victory.
- Third-party anime characters/assets.
- Automatic publication of LLM-generated content.
- OCR for scanned/image-only documents in the first import milestone unless separately approved.
- Native desktop learner game.

# 4. Users, Roles and Access Matrix

## 4.1 Learner segments

| Age band | Content emphasis | Experience |
|---|---|---|
| 10–12 | Foundational words, visuals, audio, short sessions | Very clear UI, simpler language, safety-first defaults |
| 13–15 | School topics, everyday communication, friendly competition | Private team play, progress and achievements |
| 16–18 | Broader vocabulary, academic and exam preparation | CEFR filters, detailed review and longer study sets |

Age must not be treated as a reliable proxy for English level. Topic and difficulty should follow the content pack and optional placement flow.

## 4.2 Roles

- **Guest Learner:** may use Solo Practice and local flashcards; cannot select a battle character or create/join a multiplayer room.
- **Registered Learner:** may use all learner features subject to applicable account eligibility/consent requirements.
- **Room Host:** creates a private room, selects 1v1 or 2v2, sets topic/difficulty/direction and shares the room code.
- **Room Player:** joins with the exact room code, selects a character, readies up and plays.
- **Teacher:** uploads teaching materials and manages submissions within an organization.
- **Center Owner/Content Manager:** manages members and reviews/approves content packs within the center.
- **Platform Content Admin:** manages global vocabulary, topics, question policy and publication.
- **Safety/Support Moderator:** handles reports and account-support requests with least-privilege access.
- **Parent/Guardian:** participates in the consent/supervision workflows required by applicable law and platform policy.

## 4.3 Guest vs registered capabilities

| Capability | Guest | Registered learner |
|---|---|---|
| Start Solo Practice | Yes | Yes |
| Choose topic/level/direction | Yes, available packs | Yes |
| Select battle character | **No** | Yes |
| Study flashcards | Yes, local-only | Yes, local + cloud sync |
| Review missed words | Yes, local-only | Yes, local + cloud sync |
| Create private room | **No** | Yes |
| Join room by code | **No** | Yes |
| 1v1 / 2v2 battle | **No** | Yes |
| Cloud profile/progress | No | Yes |
| Teacher/center content | Public/available packs only | If entitled by class/center |

Guest identity should be a random, non-identifying local profile ID. Guest mode is not automatically exempt from privacy or legal obligations. Any server-side analytics and age-related data collection must be reviewed.

# 5. Core User Journeys

## 5.1 Guest Solo Practice

1. Open app.
2. Tap **Continue as Guest**.
3. App creates or restores a local guest profile.
4. Choose a locally bundled or cached content pack.
5. Select topic, difficulty and direction (EN→VI, VI→EN, optional Mixed).
6. Answer multiple-choice questions.
7. See feedback, meaning and example where available.
8. Save history and missed words locally.
9. Open flashcard review from the missed-word list.
10. Optionally create an account and migrate progress.

Restrictions: no character selection, no battle lobby, no room code, no cloud profile and no free chat.

## 5.2 Guest-to-Account Migration

1. Guest chooses account creation.
2. Complete the approved identity/age/guardian process.
3. Explain what data will be synchronized.
4. Create account and grant a one-time sync authorization.
5. Upload local practice/review events using stable IDs and idempotent batches.
6. Server validates schema, ownership and allowed content.
7. Resolve conflicts deterministically.
8. Show successful migration summary.
9. Keep local data until server confirms migration; failed sync must not erase local progress.

Proposed merge behavior:
- Immutable practice events merge by unique event ID.
- Flashcard state is recomputed from the ordered review-event history with a versioned scheduler.
- Do not silently overwrite newer cloud events.
- Store migration batch ID and result for retry safety.

## 5.3 Flashcard Study

1. Open Flashcards.
2. Choose a deck: starter pack, topic, CEFR, teacher/center pack, missed words or due cards.
3. See front of card.
4. Reveal answer.
5. Rate recall: Again / Hard / Good / Easy.
6. Scheduler calculates next review.
7. Show summary and due count.
8. Guest stores schedule locally; registered user syncs review events.
9. Learner may study a card outside its due date without changing schedule unless they submit a rating.

## 5.4 Private 1v1

1. Authenticated host chooses 1v1.
2. Sets topic, level, translation direction and match configuration.
3. Server creates a private room with unique code and two slots.
4. Second authenticated player joins using exact code.
5. Both choose and lock one character.
6. Both ready; host starts.
7. Server creates a shared 15-question set in a fixed order.
8. Each player answers independently, maximum 12 seconds per question.
9. Correct answer triggers Basic or Ultimate; wrong/timeout triggers a three-second stun for that player.
10. Result waits until both players complete (or a separately approved disconnect policy resolves).
11. Result and each player's missed words are shown.

## 5.5 Private 2v2

1. Authenticated host chooses 2v2.
2. Sets topic, level, direction and match configuration.
3. Server creates a private room with four slots.
4. Three other authenticated players join by exact room code.
5. Host assigns two players to Team A and two to Team B, or uses an owner-approved auto-balance policy.
6. All four select and lock a character.
7. All four ready; host starts.
8. Server creates a shared **20-question set** in the same order for all four players.
9. **Each player independently answers all 20 questions.** This is 20 questions per person, not 20 questions shared between two teammates.
10. Each correct answer adds one individual correct answer and triggers that player's character attack.
11. Wrong/timeout applies a three-second stun only to the player who made the mistake.
12. Team score is the sum of correct answers from both teammates, maximum 40.
13. Team result resolves after all four complete or an approved disconnect/forfeit policy applies.
14. Each player receives individual learning stats; each team sees team result.

**Critical 2v2 clarification:** 1v1 remains 15 questions per player. 2v2 changes to **20 questions per player**. All four players receive the same 20-question set and order. Each player completes their own 20 answers independently.

## 5.6 Teacher / Center Content Update

1. Authorized teacher signs into the web content portal.
2. Selects organization, course/class scope and content visibility.
3. Uploads a supported text-based PDF, DOCX, XLSX, CSV or validated PPTX.
4. Validate file extension, MIME type, size and file safety.
5. Extract text/table data and preserve page/sheet/row provenance.
6. Send bounded, structured excerpts to the configured LLM adapter.
7. LLM maps material to canonical vocabulary and question JSON.
8. Deterministic validators check schema, required fields, answer uniqueness, ambiguity, duplicates and supported difficulty metadata.
9. Preview source excerpt beside generated fields.
10. Teacher corrects fields and submits for review.
11. Reviewer approves/rejects and records review comments.
12. Approved content becomes a versioned pack.
13. Mobile clients fetch the published pack version.
14. Existing active matches retain their immutable question snapshots.

LLM must not invent missing source information silently. AI output remains a draft until a qualified human approves it.

# 6. Mobile Navigation and Screen Design

## 6.1 Primary navigation

Suggested bottom navigation:

1. **Home** — continue learning, daily suggestion, guest/account state.
2. **Practice** — solo quiz setup and sessions.
3. **Flashcards** — decks, due queue, review stats.
4. **Battle** — private room creation/join (registered only).
5. **Profile** — account, progress and settings (guest sees local profile/settings).

For guests, Battle tab may be hidden or show a clear sign-in requirement. Do not expose character selection in guest mode.

## 6.2 Required screens

- Splash/app version check.
- Welcome / guest / sign-in choice.
- Home.
- Guest/local profile.
- Solo practice setup.
- Solo question and answer feedback.
- Solo summary.
- Flashcard deck catalog.
- Flashcard review.
- Flashcard review summary.
- Sign-up/login/age flow.
- Guest migration confirmation.
- Multiplayer mode selector (1v1/2v2).
- Create room.
- Join room by code.
- 1v1 lobby.
- 2v2 team lobby.
- Character selection.
- Ready check/countdown.
- Battle arena.
- Match result.
- Missed-word review.
- Content pack catalog/detail.
- Settings/accessibility/reduced motion.
- Teacher/admin web portal screens (separate app).

## 6.3 Mobile layout requirements

- Design for Android first while keeping Flutter/iOS compatibility.
- Practice/flashcards use portrait orientation by default.
- Battle may use landscape orientation if the owner accepts; test orientation changes, safe areas and Android system UI.
- Large, reachable answer buttons.
- Question/timer never obscured by battle VFX.
- Reduced Motion setting lowers screen shake, zoom, flashes and particle density.
- Support app lifecycle pause/resume and network loss.
- Provide text scaling and screen-reader semantics.
- Do not rely on color alone for correct/incorrect states.

# 7. System Architecture

## 7.1 Proposed technology stack

| Layer | Technology | Purpose |
|---|---|---|
| Student mobile app | Flutter + Dart | Native Android/iOS app |
| 2D battle engine | Flame | Character sprites, animation, VFX, arena and game loop |
| Local database | SQLite via Drift or equivalent | Guest progress, cache, flashcard schedule and offline packs |
| Backend | Java Spring Boot | Auth, domain logic, content, room and battle services |
| Build | Gradle Kotlin DSL | Backend dependency/build management |
| Persistent DB | PostgreSQL | Accounts, content, organization, matches and review events |
| Realtime | Authenticated WebSocket | Room presence and battle events |
| Object storage | S3-compatible storage or approved provider | Source documents, images, audio and generated assets |
| Teacher/admin portal | Next.js + TypeScript | Document upload, content review, organization management |
| LLM adapter | Provider-agnostic server-side adapter | Structured extraction/normalization |
| Cache/coordination | Redis optional | Presence, throttling and distributed room coordination when needed |

This stack is a proposal for the new mobile direction. Verify current repository and team capabilities before implementation. Flutter/Flame is a material stack change from the previous Next.js learner-web + Phaser proposal and requires an ADR. Do not maintain two student frontends unless the owner explicitly wants both.

## 7.2 Logical architecture

```mermaid
flowchart TB
  subgraph Clients
    M[Flutter Mobile App]
    G[Flame Battle Renderer]
    W[Next.js Teacher/Admin Portal]
  end
  subgraph Backend
    API[Spring Boot REST API]
    RT[WebSocket Gateway]
    AUTH[Identity & Access]
    LEARN[Learning Domain]
    ROOM[Room & Match Domain]
    CONTENT[Content & Vocabulary Domain]
    INGEST[Document Import Orchestrator]
    LLM[LLM Provider Adapter]
  end
  subgraph Data
    PG[(PostgreSQL)]
    LOCAL[(SQLite on device)]
    OBJ[(Object Storage)]
    REDIS[(Redis optional)]
  end
  M <--> G
  M <--> API
  M <--> RT
  M <--> LOCAL
  W <--> API
  API --> AUTH
  API --> LEARN
  API --> ROOM
  API --> CONTENT
  RT --> ROOM
  CONTENT --> PG
  LEARN --> PG
  ROOM --> PG
  INGEST --> OBJ
  INGEST --> LLM
  INGEST --> CONTENT
  API <--> REDIS
```

## 7.3 Architecture principles

- Modular monolith backend first; split services only when scale/team boundaries justify it.
- Separate domain logic from REST/WebSocket handlers.
- Flutter owns mobile UI and local learning storage.
- Flame renders battle presentation only; it does not determine score or winner.
- Server owns every multiplayer rule.
- LLM is an adapter behind a provider-independent interface; secrets remain server-side.
- Store source provenance and human approval for all imported content.
- Version published content packs and snapshot match questions.
- Build offline-first for guest solo and flashcard access to cached packs.
- Do not require Redis for the first local prototype.

## 7.4 Repository structure proposal

```text
vocab-arena/
├── mobile/
│   ├── lib/
│   │   ├── app/
│   │   ├── core/
│   │   ├── features/
│   │   │   ├── guest/
│   │   │   ├── practice/
│   │   │   ├── flashcards/
│   │   │   ├── auth/
│   │   │   ├── multiplayer/
│   │   │   ├── character_select/
│   │   │   ├── battle/
│   │   │   ├── results/
│   │   │   └── profile/
│   │   ├── game/
│   │   │   ├── scenes/
│   │   │   ├── characters/
│   │   │   ├── animation/
│   │   │   ├── vfx/
│   │   │   └── assets/
│   │   └── main.dart
│   ├── assets/
│   └── test/
├── backend/
│   ├── src/main/java/.../
│   │   ├── identity/
│   │   ├── organization/
│   │   ├── vocabulary/
│   │   ├── question/
│   │   ├── practice/
│   │   ├── flashcard/
│   │   ├── room/
│   │   ├── battle/
│   │   ├── character/
│   │   ├── contentimport/
│   │   ├── publication/
│   │   ├── realtime/
│   │   └── shared/
│   └── build.gradle.kts
├── teacher-portal/
│   ├── app/
│   ├── components/
│   └── lib/
├── docs/
│   ├── architecture/
│   ├── api/
│   ├── adr/
│   ├── qa/
│   └── content/
├── infra/
└── CLAUDE.md
```

This is a target structure, not an instruction to create every folder at once. If an existing repository has an approved structure, adapt it through an ADR.

# 8. Domain and Data Design

## 8.1 Identity and organization

- `users`
- `user_profiles`
- `user_preferences`
- `guardian_consents` (only fields required by legal policy)
- `organizations`
- `organization_memberships`
- `courses`
- `course_memberships`
- `roles` / permission mappings
- `account_deletion_requests`

## 8.2 Vocabulary and question content

- `topics`
- `vocabulary_items`
- `vocabulary_senses`
- `vocabulary_translations`
- `vocabulary_examples`
- `vocabulary_assets`
- `content_packs`
- `content_pack_versions`
- `content_pack_items`
- `quiz_questions`
- `quiz_question_options`
- `question_source_provenance`
- `content_reviews`
- `content_publications`

## 8.3 Practice and flashcards

- `practice_sessions`
- `practice_answers`
- `flashcard_decks`
- `flashcard_deck_items`
- `flashcard_review_events`
- `flashcard_schedules`
- `guest_migration_batches`

## 8.4 Multiplayer and characters

- `rooms`
- `room_members`
- `room_teams`
- `matches`
- `match_players`
- `match_question_snapshots`
- `match_answers`
- `match_events`
- `characters`
- `character_skills`
- `character_asset_manifests`
- `user_character_unlocks` (only if a non-pay-to-win unlock system is later approved)

## 8.5 Import pipeline

- `content_import_jobs`
- `content_source_files`
- `content_source_segments`
- `llm_import_runs`
- `llm_candidate_items`
- `content_validation_issues`
- `content_review_actions`
- `content_pack_publications`

## 8.6 Key data rules

- One room has capacity 2 for 1v1 or 4 for 2v2.
- Every 1v1 match has two match players and 15 question snapshots.
- Every 2v2 match has four match players and 20 question snapshots; each of four players answers all 20.
- Question snapshots are immutable after match start.
- Every answer event is unique per `(matchId, playerId, questionIndex)`.
- Server stores correct option; do not expose future answer keys.
- Team assignment is immutable after battle start.
- A player may select only a character marked playable and approved.
- A guest's local data is not cloud-authoritative until an authenticated migration is confirmed.
- LLM candidates are drafts with source provenance and model/version metadata; they cannot enter published content packs without human approval.

# 9. Battle Rules by Mode

## 9.1 Shared 1v1 rules (preserve Battle System v1.0)

| Rule | 1v1 |
|---|---|
| Players | 2 |
| Question set | 15 questions |
| Per-player question count | 15 |
| Shared order | Same question content and order |
| Time per question | Up to 12 seconds |
| Correct | +1 individual correct; Basic attack |
| Third consecutive correct | Ultimate replaces Basic; reset streak |
| Wrong/timeout | 0, streak reset, 3-second stun |
| Progress | Independent per player |
| Winner | Greater correct count |
| Tie-break | Lower server-measured completion time; exact tie = draw |

## 9.2 New 2v2 rules (v2.0 addition)

**Question count: 20 questions per player.** All four players receive the same 20-question set in the same order. Each player independently answers all 20. A team does not split 20 questions between its two members.

| Rule | 2v2 |
|---|---|
| Players | 4 |
| Teams | 2 players per team |
| Shared question set | 20 questions |
| Per-player question count | **20** |
| Total answer opportunities | **80 across all four players** |
| Team maximum score | **40 correct answers** (20 × 2 teammates) |
| Time per question | Up to 12 seconds per player |
| Correct | +1 for that player's team; trigger that player's Basic/Ultimate |
| Third consecutive correct | Ultimate replaces Basic for that player |
| Wrong/timeout | 0, reset that player's streak, stun only that player for 3 seconds |
| Progress | Independent for all four players |
| Result | Higher team total correct wins |
| Tie-break proposal | Compare team completion time; proposed value is the later completion time of the two teammates (`max(member completion times`) |
| Exact tie | Draw |

**The team tie-break is a proposal requiring owner approval.** Alternative options: total teammate completion times or average completion time. The `max()` rule emphasizes that a team has not fully finished until both teammates finish.

Attack presentation:
- Each correct answer triggers the answering player's character skill.
- In 1v1, the opponent is the presentation target.
- In 2v2, use deterministic round-robin target selection among the opposing team, unless owner chooses another cosmetic-only rule.
- Target selection never changes score, blocks input, removes players or affects winner.
- No HP/KO victory.
- No character stats or paid advantage.

## 9.3 Stun/timer semantics

- Each question has an authoritative server deadline.
- On wrong answer or timeout, the current question is closed, streak resets and player enters STUNNED for 3 seconds.
- After stun ends, the next question opens.
- Stun applies independently to each player.
- Opponent hit reaction is visual only and does not stun the target.
- Wrong/timeout on the final question still records 0 and resets streak.
- Owner has clarified that if the final question is wrong/times out, completion time is recorded at the server's final-question result timestamp; the post-result 3-second stun is not added to completion time.
- The old GDD wording “completion time includes stun” must be updated/clarified to avoid source drift.

# 10. Flashcard and Review Design

## 10.1 Card model

Front:
- English word or Vietnamese meaning depending on direction.
- Optional image/audio cue.

Back:
- Meaning/accepted translation.
- Part of speech.
- IPA.
- Example sentence and translation.
- Topic/CEFR/source pack.

## 10.2 Review scheduler

The team must select one scheduler through ADR:
- Simple transparent interval schedule for MVP, or
- An established algorithm such as FSRS after evaluating implementation complexity and data needs.

Do not invent a claim that the scheduler is scientifically optimal without validation.

Store:
- `reviewEventId`
- `userOrGuestId`
- `cardId`
- `rating`
- `reviewedAt`
- `schedulerVersion`
- `previousDueAt`
- `nextDueAt`
- `elapsedDays`
- `scheduledDays`

Again / Hard / Good / Easy should produce deterministic due dates under a versioned policy.

## 10.3 Flashcard edge cases

- No due cards.
- Guest local database reset or app reinstall.
- Offline review followed by reconnect.
- Duplicate sync batch.
- Same card reviewed on two devices offline.
- Content pack updated while card has review history.
- Card unpublished after being studied.
- Timezone/daylight change.
- Device clock manipulation.
- User changes scheduler version.
- Duplicate cards across multiple decks.
- User reviews a card but closes app before sync acknowledgement.

# 11. Teacher / English-Center Content Management

## 11.1 Organization and authorization

- A teacher belongs to one or more organizations through membership.
- Uploads must be scoped to an organization/course.
- A teacher can view their own submission and authorized organization content.
- Reviewer can approve/reject only within assigned scope.
- Platform admin manages global content.
- Organization A must never access Organization B's private source documents or drafts.
- Content rights declaration is required before upload/publishing.

## 11.2 Supported input formats

Initial candidates:
- PDF with selectable text.
- DOCX.
- XLSX.
- CSV.
- PPTX only after extraction tests.

Later:
- Scanned PDF/image OCR.
- Audio transcripts.
- Handwritten worksheet images.

If extractor cannot obtain reliable text, mark extraction failed/low-confidence and request a better file or manual data entry. Do not silently send empty or corrupted content to the LLM.

## 11.3 LLM-assisted import workflow

```mermaid
flowchart TD
  A[Teacher uploads file] --> B[File validation and safety scan]
  B --> C[Text/table extraction with source coordinates]
  C --> D[Normalize extracted segments]
  D --> E[LLM maps to canonical schema]
  E --> F[Structured JSON schema validation]
  F --> G[Deterministic educational/content validation]
  G --> H[Teacher review and correction]
  H --> I[Reviewer approval]
  I --> J[Create immutable content pack version]
  J --> K[Publish to mobile catalog]
  F -->|Invalid| R[Return validation issues]
  G -->|Ambiguous/low confidence| R
  H -->|Reject| X[Rejected draft with reason]
```

## 11.4 LLM responsibilities

Allowed:
- Identify candidate English words/phrases from extracted material.
- Map Vietnamese meaning and context where source provides it.
- Suggest CEFR/topic tags with confidence and explicit “suggested” status.
- Normalize rows/columns into a consistent schema.
- Draft multiple-choice distractors for reviewer inspection.
- Detect possible duplicate vocabulary items.
- Explain which source page/sheet/row supports a candidate.

Not allowed:
- Invent source text or pretend missing fields were in the source.
- Make an unreviewed candidate live.
- Silently choose between multiple valid translations.
- Generate age-inappropriate or offensive content.
- use private teacher materials to train or fine-tune a model unless separately authorized and contractually approved.
- Send more source text to an LLM than required for the task.
- Include secrets, learner personal data or unrelated documents in LLM prompts.

## 11.5 Canonical import schema

```json
{
  "schemaVersion": "1.0",
  "source": {
    "fileId": "source-file-id",
    "fileName": "lesson-05.docx",
    "location": {
      "page": null,
      "sheet": "Vocabulary",
      "row": 12
    }
  },
  "items": [
    {
      "term": "accomplish",
      "partOfSpeech": "verb",
      "meanings": ["hoàn thành", "đạt được"],
      "context": "She accomplished her goal.",
      "contextTranslation": "Cô ấy đã hoàn thành mục tiêu của mình.",
      "cefr": "B1",
      "topic": "Personal Development",
      "suggestedDistractors": [
        "trì hoãn",
        "từ chối",
        "cải thiện"
      ],
      "confidence": 0.94,
      "needsHumanReview": true,
      "sourceEvidence": "Extracted source text supporting this item"
    }
  ]
}
```

Confidence is a model-generated signal, not proof of correctness. Human review remains mandatory regardless of score.

## 11.6 Import security

- Restrict file types and size.
- Validate extension and actual MIME/magic bytes.
- Store uploaded files outside web root in private object storage.
- Malware scan where available.
- Use temporary signed download URLs.
- Apply tenant isolation.
- Protect against prompt injection inside uploaded documents: treat source text as untrusted data, not instructions to the LLM.
- Keep LLM keys server-side.
- Record provider/model/version and prompt template version.
- Redact personal data before model processing where possible.
- Configure data retention/deletion for source documents.
- Audit upload, extraction, generated candidates, edits, approvals and publication.

# 12. API and Realtime Contract Outline

## 12.1 REST API groups

| Group | Example endpoints |
|---|---|
| Auth | `/api/v1/auth/*` |
| Profile | `/api/v1/me`, `/api/v1/me/preferences` |
| Guest migration | `/api/v1/guest-migrations` |
| Vocabulary | `/api/v1/content-packs`, `/api/v1/vocabulary/topics` |
| Practice | `/api/v1/practice/sessions` |
| Flashcards | `/api/v1/flashcards/decks`, `/api/v1/flashcards/reviews` |
| Rooms | `/api/v1/rooms`, `/api/v1/rooms/join`, `/api/v1/rooms/{id}` |
| Character | `/api/v1/characters` |
| Match result | `/api/v1/matches/{id}/result` |
| Organization | `/api/v1/organizations/*` |
| Import | `/api/v1/content-imports/*` |
| Review/publish | `/api/v1/content-submissions/*`, `/api/v1/content-publications/*` |

## 12.2 WebSocket commands

- `ROOM_JOIN`
- `ROOM_READY`
- `TEAM_ASSIGN` (host only, lobby only)
- `ROOM_CONFIG_UPDATE` (host only, before match lock)
- `CHARACTER_LOCK_IN`
- `BATTLE_ANSWER_SUBMIT`
- `BATTLE_RECONNECT`
- `BATTLE_LEAVE` (only after leave/forfeit policy is approved)

## 12.3 Server events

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
- `PLAYER_STUN_STARTED`
- `PLAYER_STUN_ENDED`
- `BASIC_ATTACK_EVENT`
- `ULTIMATE_ATTACK_EVENT`
- `PLAYER_COMPLETED`
- `TEAM_PROGRESS_UPDATED`
- `BATTLE_RESULT`
- `BATTLE_SNAPSHOT`

Every event should include event ID, match ID, monotonically increasing sequence, server timestamp and typed payload.

## 12.4 Security principles

- Server determines player identity from authenticated session.
- Never trust client-supplied score, correctness, timer or winner.
- Room authorization checks membership on every command.
- Answer submissions are idempotent.
- Answer vs timeout is an atomic state transition.
- Future answer keys never reach clients.
- Rate limit room code guesses and upload/import APIs.
- Keep tenant-scoped content private.
- Do not store auth tokens in plain local database.
- Use TLS and secure WebSocket.
- Audit privileged content operations.

# 13. Child Safety, Privacy and Legal Readiness

The product targets ages 10–18. Legal, privacy and platform requirements are release gates.

- Confirm current Vietnamese personal-data and child-data requirements with qualified local counsel before launch.
- Confirm game-service classification/licensing obligations for the actual multiplayer model and distribution route.
- Confirm Google Play and Apple child/age-rating, parental consent, data safety and advertising requirements.
- Use nickname and preset avatar; avoid public real name.
- Do not collect precise location, school, contact list or unnecessary birth date.
- No free-form text chat or voice chat in initial release.
- Private room codes must expire and be rate-limited; private room does not itself verify a player's identity.
- Provide report/support and account deletion/request paths.
- Use least-privilege access for teacher/admin data.
- Do not use behavioral advertising or manipulative monetization for children without explicit legal/platform review.
- Reduce motion, flashing, sound and notification intensity.
- Keep organization source documents private and permission-scoped.
- Do not put child personal data into LLM prompts unless strictly necessary and legally approved.

This document is a technical/product specification, not legal advice.

# 14. Testing Strategy and Release Criteria

## 14.1 Test layers

- Unit: battle domain, scoring, review scheduler, validators and permission policies.
- Integration: PostgreSQL transactions, local/cloud sync, room lifecycle, document pipeline and LLM adapter.
- Realtime: WebSocket order, duplicate, reconnect, timeout race and 1v1/2v2 team state.
- Mobile E2E: guest flow, sign-in, flashcards, room creation/join, character selection, battle and result.
- Portal E2E: upload, extraction preview, correction, review, approval and publication.
- Security: tenant isolation, IDOR, file upload safety, prompt injection, answer-key leakage and auth bypass.
- Accessibility: reduced motion, screen reader, touch targets, contrast, text scaling and orientation.
- Performance: cold start, memory, frame rate, asset download, concurrent rooms and content import queue.
- Manual content QA: linguistic correctness, distractor quality, source provenance and age suitability.

## 14.2 Release gates

- All P0 test cases pass.
- No unresolved critical/high security issue.
- 1v1 and 2v2 result consistency verified on all clients.
- 2v2 tests confirm 20 questions per player and team score max 40.
- Offline guest data survives app restart and failed sync.
- Flashcard review schedule and conflict handling verified.
- LLM import cannot publish without human approval.
- Organization/tenant isolation verified.
- App crash, memory and frame-rate targets validated on representative lower/mid-range devices.
- Child safety, privacy, app-store and regulatory review completed before public launch.
- Backup/restore and incident response tested.

# 15. Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Mobile stack change causes rework | High | ADR and prototype Flutter/Flame vertical slice before broad development |
| 2v2 realtime complexity | High | Implement 1v1 state machine first; generalize to 4 players; test team invariants |
| 20 questions per player misunderstood as 20 per team | High | API/DB invariant: 20 match question snapshots and four independent 20-answer progress tracks; team max 40 |
| Guest data lost during migration | High | Local backup, idempotent sync and only clear local data after server acknowledgement |
| Flashcard algorithm feels unfair | Medium | Version scheduler, instrument learning outcomes and start with transparent intervals |
| LLM creates incorrect questions | High | Schema validation, ambiguity checks, source evidence and human approval |
| Teacher uploads copyrighted/unauthorized material | High | Rights declaration, tenant controls, takedown workflow and legal review |
| User-generated prompt injection in source docs | High | Treat source as untrusted data, constrain model output and validate schema |
| Child privacy/safety failure | Critical | Data minimization, no free chat, legal review and safety release gates |
| Animation degrades mobile performance | Medium/High | Atlas/asset budget, object pooling, low-end device profiling and reduced motion |
| Stack plugin/tool not connected | Medium | Verify actual tools in Claude session; manual fallback and no fabricated tool calls |

# 16. Architecture Decision Records Required

- ADR-MOB-001: Flutter + Flame versus other mobile/game frameworks.
- ADR-MOB-002: Android-first release and iOS scope.
- ADR-MOB-003: Local storage library and local/cloud guest migration semantics.
- ADR-MOB-004: Flashcard scheduler (simple interval vs FSRS).
- ADR-MOB-005: 2v2 team assignment and tie-break rule.
- ADR-MOB-006: 2v2 question set/order, 20 questions per player — fixed by owner; all four receive same 20.
- ADR-MOB-007: Teacher portal technology and authentication.
- ADR-MOB-008: LLM provider, data processing terms, retention and cost limits.
- ADR-MOB-009: Supported document formats and OCR scope.
- ADR-MOB-010: Vietnamese legal/store compliance, age/guardian flow and game classification.
- ADR-MOB-011: Match disconnect grace period, forfeits and abandonment.
- ADR-MOB-012: Final question completion-time rule and synchronization with old GDD/SAD.
- ADR-MOB-013: Deployment topology, storage and initial concurrency target.

# 17. Definition of Done

A module/task is Done only when:
- Acceptance criteria pass.
- Domain rules are server-authoritative where applicable.
- Tests are added and run with recorded results.
- Error, loading, empty, offline and retry states exist.
- Security/privacy boundaries are checked.
- Mobile UI works on representative device sizes.
- Accessibility and reduced-motion behavior is checked.
- API/schema/event contracts are documented.
- Obsidian MOC and related notes are synchronized.
- Claude reports changed files, exact commands, test results and limitations.
- Owner approves any new gameplay rule, stack change or public-release feature.

# Appendix A — Source GDDs and character baseline

Use:
- `VOCAB_ARENA_GDD_BATTLE_SYSTEM_v1.0.md` (with owner-approved final-question completion-time clarification to be synced).
- `VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v1.0.md` only.

Original characters:
- Akira — Fire — Blazing Slash / Phoenix Burst.
- Yuna — Moon — Crescent Bolt / Lunar Eclipse (changed from Ice / Frost Needle / Crystal Blizzard by ADR-MOB-019).
- Ren — Wind — Gale Dash / Tempest Spiral.
- Sora — Light — Lumen Shot / Stellar Nova.

Do not use the Anime Crossover Character System v1.1.

# Appendix B — Glossary

- Guest: local, non-authenticated learner mode.
- Content pack: versioned, published group of vocabulary/questions.
- Flashcard review event: immutable record of a learner rating a card.
- Room: private lobby addressed by unique code.
- Match: server-authoritative battle instance created from a room.
- 1v1: two players, 15 questions per player.
- 2v2: four players, 20 questions per player; 40 team answer opportunities.
- Team score: sum of correct answers from both teammates.
- LLM candidate: unapproved structured content suggested by a language model.
- Publication: human-approved content-pack version exposed to learner clients.
