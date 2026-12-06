package com.vocabarena.battle.domain;

import static com.vocabarena.battle.domain.MockQuestions.ALICE;
import static com.vocabarena.battle.domain.MockQuestions.BOB;
import static com.vocabarena.battle.domain.MockQuestions.at;
import static com.vocabarena.battle.domain.MockQuestions.correct;
import static com.vocabarena.battle.domain.MockQuestions.wrong;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CompletionAndResultTest {

    private static final String ALL_CORRECT = "CCCCCCCCCCCCCCC";

    @Test
    void afterQuestionFifteenThePlayerWaitsAndCannotAnswerAnyMore() {
        Match match = MockQuestions.startedMatch();

        List<BattleEvent> events = play(match, ALICE, ALL_CORRECT, 1_000, 1_000);

        assertTrue(events.contains(new BattleEvent.PlayerCompleted(ALICE, at(15_000), Duration.ofSeconds(15))));
        assertTrue(events.stream().noneMatch(e -> e instanceof BattleEvent.QuestionOpened o && o.questionNumber() > 15));
        assertEquals(PlayerStatus.WAITING_FOR_OPPONENT, match.player(ALICE).status());
        CommandValidationTest.assertRejected(match.submitAnswer("again", ALICE, 15, correct(15), at(16_000)),
                RejectReason.PLAYER_COMPLETED);
        assertEquals(MatchStatus.IN_PROGRESS, match.status());
        assertTrue(match.result().isEmpty(), "result is not final until both players finish");
    }

    @Test
    void wrongAnswerOnQuestionFifteenStillScoresZeroButAddsNoStunToCompletionTime() {
        Match match = MockQuestions.startedMatch();

        List<BattleEvent> events = play(match, ALICE, "CCCCCCCCCCCCCCW", 1_000, 1_000);

        assertTrue(events.contains(new BattleEvent.StunStarted(ALICE, 15, at(15_000), at(18_000))),
                "stun animation may still play");
        PlayerSnapshot alice = match.player(ALICE);
        assertEquals(Duration.ofSeconds(15), alice.completionTime());
        assertEquals(14, alice.correctCount());
        assertEquals(1, alice.wrongCount());
        assertEquals(0, alice.correctStreak());
        assertEquals(PlayerStatus.WAITING_FOR_OPPONENT, alice.status());
    }

    @Test
    void timeoutOnQuestionFifteenEndsAtThatQuestionsDeadline() {
        Match match = MockQuestions.startedMatch();
        play(match, ALICE, "CCCCCCCCCCCCCC", 1_000, 1_000); // q15 opens at 14s, deadline 26s

        match.advanceTime(at(40_000));

        PlayerSnapshot alice = match.player(ALICE);
        assertEquals(Duration.ofSeconds(26), alice.completionTime());
        assertEquals(1, alice.timeoutCount());
        assertEquals(PlayerStatus.WAITING_FOR_OPPONENT, alice.status());
    }

    @Test
    void stunOnEarlierQuestionsCountsTowardsCompletionTime() {
        Match match = MockQuestions.startedMatch();

        play(match, ALICE, "WCCCCCCCCCCCCCC", 1_000, 1_000); // q1 wrong at 1s, stun to 4s, then 14 answers 5s..18s

        assertEquals(Duration.ofSeconds(18), match.player(ALICE).completionTime());
    }

    @Test
    void matchResolvesOnlyWhenBothPlayersHaveFinished() {
        Match match = MockQuestions.startedMatch();
        List<BattleEvent> events = play(match, new Plan(ALICE, ALL_CORRECT, 1_000, 1_000),
                new Plan(BOB, ALL_CORRECT, 1_000, 1_100));

        assertTrue(events.contains(new BattleEvent.MatchResolved(MatchResult.win(ALICE, BOB), at(16_400))));
        assertEquals(MatchStatus.COMPLETED, match.status());
        assertEquals(PlayerStatus.MATCH_FINISHED, match.player(ALICE).status());
        assertEquals(PlayerStatus.MATCH_FINISHED, match.player(BOB).status());
        CommandValidationTest.assertRejected(match.submitAnswer("late", BOB, 15, correct(15), at(20_000)),
                RejectReason.MATCH_NOT_IN_PROGRESS);
    }

    @Test
    void moreCorrectAnswersWinsEvenAgainstAFasterOpponent() {
        Match match = MockQuestions.startedMatch();
        play(match, new Plan(ALICE, ALL_CORRECT, 2_000, 2_000),      // 15 correct, finishes at 30s
                new Plan(BOB, "WCCCCCCCCCCCCCC", 500, 100));         // 14 correct, finishes at 4.9s
        assertEquals(Duration.ofMillis(4_900), match.player(BOB).completionTime());

        assertEquals(MatchResult.win(ALICE, BOB), match.result().orElseThrow());
    }

    @Test
    void equalCorrectAnswersAreDecidedByLowerCompletionTime() {
        Match match = MockQuestions.startedMatch();
        play(match, new Plan(ALICE, ALL_CORRECT, 1_100, 1_100), new Plan(BOB, ALL_CORRECT, 1_000, 1_000));

        assertEquals(MatchResult.win(BOB, ALICE), match.result().orElseThrow());
    }

    @Test
    void equalCorrectAnswersAndEqualCompletionTimeIsADraw() {
        Match match = MockQuestions.startedMatch();
        play(match, new Plan(ALICE, ALL_CORRECT, 1_000, 1_000), new Plan(BOB, ALL_CORRECT, 1_000, 1_000));

        MatchResult result = match.result().orElseThrow();
        assertEquals(MatchResult.Outcome.DRAW, result.outcome());
        assertNull(result.winnerId());
        assertFalse(result.equals(MatchResult.win(ALICE, BOB)));
    }

    /** A scripted player: 'C' correct, 'W' wrong. Next answer comes {@code gap} ms after the question opened. */
    record Plan(String player, String pattern, long firstAt, long gap) {
    }

    static List<BattleEvent> play(Match match, String player, String pattern, long firstAt, long gap) {
        return play(match, new Plan(player, pattern, firstAt, gap));
    }

    /** Replays every planned answer of all players in time order and fails if any answer is rejected. */
    static List<BattleEvent> play(Match match, Plan... plans) {
        record Step(long at, String player, int n, boolean ok) {
        }
        List<Step> steps = new ArrayList<>();
        for (Plan plan : plans) {
            long t = plan.firstAt();
            for (int i = 0; i < plan.pattern().length(); i++) {
                boolean ok = plan.pattern().charAt(i) == 'C';
                steps.add(new Step(t, plan.player(), i + 1, ok));
                t += ok ? plan.gap() : 3_000 + plan.gap();
            }
        }
        steps.sort(java.util.Comparator.comparingLong(Step::at));
        List<BattleEvent> events = new ArrayList<>();
        for (Step s : steps) {
            List<BattleEvent> out = match.submitAnswer(s.player() + "-" + s.n(), s.player(), s.n(),
                    s.ok() ? correct(s.n()) : wrong(s.n()), at(s.at()));
            assertTrue(out.stream().noneMatch(BattleEvent.AnswerRejected.class::isInstance), "rejected: " + out);
            events.addAll(out);
        }
        return events;
    }
}
