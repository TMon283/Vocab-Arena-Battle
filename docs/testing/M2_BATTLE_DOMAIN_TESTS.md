---
type: test-report
project: Vocab Arena
milestone: M2 — Core Battle Logic & Tests
date: 2026-12-06
source: repo/docs/testing/M2_BATTLE_DOMAIN_TESTS.md
---

# M2 — Battle Domain: test coverage

Package `com.vocabarena.battle.domain` (`backend/src/main/java/...`) is pure Java with no Spring, database or WebSocket imports. Tests live in `backend/src/test/java/com/vocabarena/battle/domain/` and use JUnit 5 with mock questions (`MockQuestions`, 15 questions × 4 options, option `a` is always correct).

Rules come from [[VOCAB_ARENA_GDD_BATTLE_SYSTEM_v2.0]] (1v1 part), [[VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v2.0]], [[ADR-010-question-timer-start|ADR-010]] and [[ADR-012-completion-time-end-point|ADR-012]].

## Public API (domain)

| Method | Purpose |
|---|---|
| `new Match(config, questions, playerA, playerB)` | Validates 15 questions × 4 options and two distinct players |
| `start(now)` | `BattleStarted` + `QuestionOpened(q1)` for both players, deadline = now + 12 s |
| `submitAnswer(requestId, playerId, questionNumber, optionId, now)` | Grades the answer or returns `AnswerRejected`; never throws for rule violations |
| `advanceTime(now)` | Applies due timeouts and stun endings; for a scheduler or before reads |
| `player(id)` / `status()` / `result()` | Read-only snapshots |

All time is passed in by the caller, so tests are deterministic. Every state change runs inside one `synchronized` method, so an answer and a timeout can never both be recorded for the same question.

## Battle GDD v1.0 §11 — acceptance criteria → tests

| AC | Criterion | Test(s) |
|---|---|---|
| 1 | Same 15 questions; per-player order since ADR-022 | `MatchSetupTest.startOpensQuestionOneForBothPlayers…`, `…eachPlayerCanGetTheSameQuestionsInTheirOwnOrder`, `…bothPlayersMustGetTheSameQuestionSet` |
| 2 | Independent progress and timers | `WrongAnswerAndTimeoutTest.deadlineIsMeasuredFromWhenThatPlayerOpenedTheQuestion`, `…penaltiesAndAttacksOfOnePlayerNeverBlockTheOpponent` |
| 3 | Exactly 4 options, exactly one correct | `MatchSetupTest.matchRequiresFourOptionsPerQuestion`, `…questionRequiresCorrectOptionToBeOneOfItsOptions`, `…questionRejectsDuplicateOptionIds` |
| 4 | Correct = +1 and Basic Attack | `ScoringAndStreakTest.correctAnswerScoresOneTriggersBasicAttack…` |
| 5 | 3 in a row = Ultimate, then streak resets | `ScoringAndStreakTest.thirdConsecutiveCorrectAnswerTriggersUltimateInsteadOfBasic…`, `…sixConsecutiveCorrectAnswersTriggerTwoUltimates` |
| 6 | Wrong = 0, reset streak, 3 s stun | `WrongAnswerAndTimeoutTest.wrongAnswerScoresZeroResetsStreakAndStuns…`, `…nextQuestionOpensExactlyWhenStunEnds`, `…lateTickStillOpensNextQuestionAtTheStunEndTime` |
| 7 | 12 s timeout = wrong + stun | `WrongAnswerAndTimeoutTest.answerWindowIsTwelveSecondsPerPlayer…`, `…idlePlayerKeepsTimingOutQuestionByQuestion` |
| 8 | No answer during stun; no re-answer | `CommandValidationTest.answerDuringStunIsRejectedWithoutPenalty`, `…anAlreadyRecordedQuestionCannotBeAnsweredAgain`, `IdempotencyAndRaceTest.*` |
| 9 | Animation never blocks the next question | Domain part: the next question opens at the moment the answer is recorded (`ScoringAndStreakTest.correctAnswer…OpensNextQuestionImmediately`). UI part → M5/M7 |
| 10 | Server computes the result | The result exists only inside `Match`; there is no client input for score or winner. Wire-level check → M4/M5 |
| 11 | More correct wins even if slower | `CompletionAndResultTest.moreCorrectAnswersWinsEvenAgainstAFasterOpponent` |
| 12 | Tie → lower completion time; equal → draw | `CompletionAndResultTest.equalCorrectAnswersAreDecidedByLowerCompletionTime`, `…equalCorrectAnswersAndEqualCompletionTimeIsADraw` |
| 13 | No character advantage | By design: `Match` takes no character input (characters arrive in M6 as presentation keys only) |
| 14 | Result only after both finish | `CompletionAndResultTest.matchResolvesOnlyWhenBothPlayersHaveFinished`, `…afterQuestionFifteenThePlayerWaitsAndCannotAnswerAnyMore` |
| 15 | Wrong/timeout words kept for review | `PlayerSnapshot.answers()` keeps every `AnswerRecorded` with `questionId` and outcome. Persistence → M5 |

## Decisions and extra rules

| Rule | Test(s) |
|---|---|
| ADR-010: deadline = that player's question-open time + 12 s; an answer exactly at the deadline is accepted | `WrongAnswerAndTimeoutTest.answerWindowIsTwelveSeconds…`, `CommandValidationTest.answerExactlyAtTheDeadlineIsAccepted` |
| ADR-012: completion time stops when Q15 is recorded; no stun added for Q15 | `CompletionAndResultTest.wrongAnswerOnQuestionFifteen…`, `…timeoutOnQuestionFifteenEndsAtThatQuestionsDeadline`, `…stunOnEarlierQuestionsCountsTowardsCompletionTime` |
| Character GDD §5.2 streak example table | `WrongAnswerAndTimeoutTest.characterGddStreakExampleTable` |
| Character GDD: opponent hit never locks input | `WrongAnswerAndTimeoutTest.penaltiesAndAttacksOfOnePlayerNeverBlockTheOpponent` |
| Idempotent `requestId` (per player) | `IdempotencyAndRaceTest.duplicateRequestIdIsIgnoredAndScoresOnlyOnce`, `…requestIdsAreScopedPerPlayer` |
| Answer vs timeout race → exactly one outcome (200 rounds each) | `IdempotencyAndRaceTest.concurrentAnswers…`, `…answerRacingTheTimeoutRecordsExactlyOneOutcome` |
| Late answer: rejected, and the timeout events are still returned | `CommandValidationTest.answerAfterTheDeadlineIsRejectedAndTheTimeoutEventsAreStillReturned` |
| Server time never moves backwards (requests stamped before the lock): answer time can't be negative | `IdempotencyAndRaceTest.anOutOfOrderTimestampCannotMakeAnAnswerFasterThanTheQuestionItself` |
| Reading an unknown player fails clearly | `IdempotencyAndRaceTest.readingAnUnknownPlayerFailsWithAClearError` |

## Verification log

- **M2.12 review (2026-12-06):** 2 findings fixed with TDD: monotonic server time, and a clear error for an unknown player. 42 tests.

- **TDD:** each of the 5 cycles was seen failing first (compile errors for missing types, then real assertion failures), then made green.
- **Mutation checks:** each of these deliberate bugs made at least 2 tests fail:
  - removing `synchronized`;
  - making the deadline exclusive;
  - inverting the time tie-break;
  - adding the Q15 stun to completion time (option B of ADR-012);
  - not resetting the streak after an Ultimate.
- **Where the 40 tests were run:** in Claude's cloud sandbox on JDK 21, with a local stand-in for the JUnit 5 `Assertions`/`@Test` subset, because Maven Central is blocked there. **Authoritative run:** ✅ all M2 tests (42) pass with `.\gradlew.bat test` on the owner's machine (2026-12-06 22:30).

## Known limits (deliberate, for later milestones)

- Per-player option shuffling is a presentation concern; grading uses stable option ids. Shuffling happens in M4/M5.
- Disconnect, forfeit and abandonment (ADR-003) are not modelled yet.
- `Match` is in-memory. Persistence and scheduler wiring come in M5.
