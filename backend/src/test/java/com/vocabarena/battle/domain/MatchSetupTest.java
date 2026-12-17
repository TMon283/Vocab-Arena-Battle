package com.vocabarena.battle.domain;

import static com.vocabarena.battle.domain.MockQuestions.ALICE;
import static com.vocabarena.battle.domain.MockQuestions.BOB;
import static com.vocabarena.battle.domain.MockQuestions.T0;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class MatchSetupTest {

    @Test
    void defaultConfigMatchesBattleGddV1() {
        BattleConfig c = BattleConfig.DEFAULT;
        assertEquals(15, c.questionCount());
        assertEquals(4, c.optionsPerQuestion());
        assertEquals(Duration.ofSeconds(12), c.answerTime());
        assertEquals(Duration.ofSeconds(3), c.stunDuration());
        assertEquals(3, c.ultimateStreak());
    }

    @Test
    void questionRequiresCorrectOptionToBeOneOfItsOptions() {
        assertThrows(IllegalArgumentException.class,
                () -> new Question("q1", List.of("a", "b", "c", "d"), "x"));
    }

    @Test
    void questionRejectsDuplicateOptionIds() {
        assertThrows(IllegalArgumentException.class,
                () -> new Question("q1", List.of("a", "a", "c", "d"), "a"));
    }

    @Test
    void matchRequiresExactlyFifteenQuestions() {
        assertThrows(IllegalArgumentException.class,
                () -> new Match(BattleConfig.DEFAULT, MockQuestions.list(14), ALICE, BOB));
    }

    @Test
    void matchRequiresFourOptionsPerQuestion() {
        List<Question> questions = new java.util.ArrayList<>(MockQuestions.fifteen());
        questions.set(4, new Question("q5", List.of("a", "b", "c"), "a"));
        assertThrows(IllegalArgumentException.class, () -> new Match(BattleConfig.DEFAULT, questions, ALICE, BOB));
    }

    @Test
    void matchRequiresTwoDifferentPlayers() {
        assertThrows(IllegalArgumentException.class,
                () -> new Match(BattleConfig.DEFAULT, MockQuestions.fifteen(), ALICE, ALICE));
    }

    @Test
    void startOpensQuestionOneForBothPlayersWithTwelveSecondDeadline() {
        Match match = MockQuestions.newMatch();

        List<BattleEvent> events = match.start(T0);

        assertEquals(List.of(
                new BattleEvent.BattleStarted(T0),
                new BattleEvent.QuestionOpened(ALICE, 1, "q1", T0, T0.plusSeconds(12)),
                new BattleEvent.QuestionOpened(BOB, 1, "q1", T0, T0.plusSeconds(12))), events);
        assertEquals(MatchStatus.IN_PROGRESS, match.status());
    }

    @Test
    void bothPlayersAnswerTheSameQuestionsInTheSameOrder() {
        Match match = MockQuestions.startedMatch();

        List<BattleEvent> alice = match.submitAnswer("r1", ALICE, 1, MockQuestions.correct(1), T0.plusSeconds(1));
        List<BattleEvent> bob = match.submitAnswer("r2", BOB, 1, MockQuestions.correct(1), T0.plusSeconds(2));

        assertEquals("q2", lastOpened(alice).questionId());
        assertEquals("q2", lastOpened(bob).questionId());
    }

    @Test
    void eachPlayerCanGetTheSameQuestionsInTheirOwnOrder() {
        List<Question> reversed = new java.util.ArrayList<>(MockQuestions.fifteen());
        java.util.Collections.reverse(reversed);
        Match match = new Match(BattleConfig.DEFAULT, MockQuestions.fifteen(), reversed, ALICE, BOB);

        List<BattleEvent> start = match.start(T0);
        List<BattleEvent> bob = match.submitAnswer("r1", BOB, 1, MockQuestions.correct(15), T0.plusSeconds(1));

        assertEquals(List.of(
                new BattleEvent.BattleStarted(T0),
                new BattleEvent.QuestionOpened(ALICE, 1, "q1", T0, T0.plusSeconds(12)),
                new BattleEvent.QuestionOpened(BOB, 1, "q15", T0, T0.plusSeconds(12))), start);
        assertTrue(bob.stream().anyMatch(e -> e instanceof BattleEvent.AnswerRecorded a
                && a.questionId().equals("q15") && a.outcome() == AnswerOutcome.CORRECT), "graded by Bob's question");
        assertEquals("q14", lastOpened(bob).questionId());
    }

    @Test
    void bothPlayersMustGetTheSameQuestionSet() {
        List<Question> other = new java.util.ArrayList<>(MockQuestions.fifteen());
        other.set(0, new Question("q99", List.of("w", "x", "y", "z"), "w"));
        assertThrows(IllegalArgumentException.class,
                () -> new Match(BattleConfig.DEFAULT, MockQuestions.fifteen(), other, ALICE, BOB));
    }

    @Test
    void cannotStartTwice() {
        Match match = MockQuestions.startedMatch();
        assertThrows(IllegalStateException.class, () -> match.start(T0));
    }

    static BattleEvent.QuestionOpened lastOpened(List<BattleEvent> events) {
        return events.stream().filter(BattleEvent.QuestionOpened.class::isInstance)
                .map(BattleEvent.QuestionOpened.class::cast).reduce((a, b) -> b).orElseThrow();
    }
}
