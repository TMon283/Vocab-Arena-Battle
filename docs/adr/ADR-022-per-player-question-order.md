---
type: adr
id: ADR-022
status: Accepted
date: 2026-12-17
source: repo/docs/adr/ADR-022-per-player-question-order.md
---

# ADR-022 — Same question set, per-player order of questions and options

## Context
BR-002 and [[ADR-019-2v2-battle|ADR-019]] gave every player the same questions **in the same order**, with the options in the same order too. Players sitting together could copy the answer position from each other's screen.

## Decision (owner, 2026-12-17)
- Every player in a match still gets the **same question set** (same words, same prompts, same options), so the difficulty stays equal.
- When the match is created, the server shuffles, **for each player separately** (`SecureRandom`):
  - the order of the questions, and
  - the order of the 4 options inside each question.
- Question and option ids do not change, so grading, scoring, streaks, stun and tie-break rules are unchanged.
- `match_questions` keeps the original order; `match_answers.question_number` refers to that original question, whatever position the player saw it in.
- Applies to 1v1 now and to 2v2 ([[ADR-019-2v2-battle|ADR-019]]) when it is built.

## Rejected
- Different question sets per player — difficulty would no longer be equal.

## Consequences
- A player may meet the harder words earlier or later than the opponent; this can change when an Ultimate streak happens, but not the total score.
- `PLAYER_PROGRESS_UPDATED.questionNumber` and attack events carry the actor's own position (how far they are), not a shared question id.
- Tests: `MatchSetupTest.eachPlayerCanGetTheSameQuestionsInTheirOwnOrder`, `…bothPlayersMustGetTheSameQuestionSet`, `QuestionGeneratorTest.shuffledCopyKeepsQuestionsAndIdsButReordersThem`, `BattleIntegrationTest` (same set, different order).

## Status
**Accepted by the owner on 2026-12-17.** Changes BR-002, BR-018 and ADR-019 on question order only.
