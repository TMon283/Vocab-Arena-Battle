package com.vocabarena.battle.domain;

import static com.vocabarena.battle.domain.MockQuestions.ALICE;
import static com.vocabarena.battle.domain.MockQuestions.BOB;
import static com.vocabarena.battle.domain.MockQuestions.at;
import static com.vocabarena.battle.domain.MockQuestions.correct;
import static com.vocabarena.battle.domain.MockQuestions.wrong;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class WrongAnswerAndTimeoutTest {

    @Test
    void wrongAnswerScoresZeroResetsStreakAndStunsForThreeSecondsWithoutAttack() {
        Match match = MockQuestions.startedMatch();
        match.submitAnswer("r1", ALICE, 1, correct(1), at(1_000));
        match.submitAnswer("r2", ALICE, 2, correct(2), at(2_000));

        List<BattleEvent> events = match.submitAnswer("r3", ALICE, 3, wrong(3), at(5_000));

        assertEquals(List.of(
                new BattleEvent.AnswerRecorded(ALICE, 3, "q3", AnswerOutcome.WRONG, wrong(3), correct(3),
                        at(5_000), Duration.ofMillis(3_000)),
                new BattleEvent.StunStarted(ALICE, 3, at(5_000), at(8_000))), events);
        PlayerSnapshot alice = match.player(ALICE);
        assertEquals(PlayerStatus.STUNNED, alice.status());
        assertEquals(2, alice.correctCount());
        assertEquals(1, alice.wrongCount());
        assertEquals(0, alice.correctStreak());
    }

    @Test
    void nextQuestionOpensExactlyWhenStunEnds() {
        Match match = MockQuestions.startedMatch();
        match.submitAnswer("r1", ALICE, 1, wrong(1), at(5_000));

        assertEquals(List.of(), match.advanceTime(at(7_999)));
        assertEquals(List.of(
                new BattleEvent.StunEnded(ALICE, at(8_000)),
                new BattleEvent.QuestionOpened(ALICE, 2, "q2", at(8_000), at(20_000))), match.advanceTime(at(8_000)));
        assertEquals(PlayerStatus.ANSWERING, match.player(ALICE).status());
    }

    @Test
    void lateTickStillOpensNextQuestionAtTheStunEndTime() {
        Match match = MockQuestions.startedMatch();
        match.submitAnswer("r1", ALICE, 1, wrong(1), at(5_000));

        List<BattleEvent> events = match.advanceTime(at(9_500));

        assertTrue(events.contains(new BattleEvent.QuestionOpened(ALICE, 2, "q2", at(8_000), at(20_000))));
    }

    @Test
    void answerWindowIsTwelveSecondsPerPlayerAndTimeoutIsRecordedAtTheDeadline() {
        Match match = MockQuestions.startedMatch();

        assertEquals(List.of(), match.advanceTime(at(12_000)), "deadline itself is still inside the window");
        List<BattleEvent> events = match.advanceTime(at(12_001));

        assertEquals(List.of(
                new BattleEvent.AnswerRecorded(ALICE, 1, "q1", AnswerOutcome.TIMEOUT, null, correct(1),
                        at(12_000), Duration.ofSeconds(12)),
                new BattleEvent.StunStarted(ALICE, 1, at(12_000), at(15_000)),
                new BattleEvent.AnswerRecorded(BOB, 1, "q1", AnswerOutcome.TIMEOUT, null, correct(1),
                        at(12_000), Duration.ofSeconds(12)),
                new BattleEvent.StunStarted(BOB, 1, at(12_000), at(15_000))), events);
        assertEquals(1, match.player(ALICE).timeoutCount());
        assertEquals(0, match.player(ALICE).wrongCount());
    }

    @Test
    void deadlineIsMeasuredFromWhenThatPlayerOpenedTheQuestion() {
        Match match = MockQuestions.startedMatch();
        match.submitAnswer("r1", ALICE, 1, correct(1), at(4_000)); // Alice's q2 deadline = 16s, Bob's q1 = 12s

        match.advanceTime(at(13_000));

        assertEquals(0, match.player(ALICE).timeoutCount());
        assertEquals(1, match.player(BOB).timeoutCount());
    }

    @Test
    void idlePlayerKeepsTimingOutQuestionByQuestion() {
        Match match = MockQuestions.startedMatch();

        match.advanceTime(at(30_000)); // q1 times out at 12s, stun to 15s, q2 times out at 27s, stun to 30s

        PlayerSnapshot alice = match.player(ALICE);
        assertEquals(2, alice.timeoutCount());
        assertEquals(3, alice.currentQuestion());
        assertEquals(PlayerStatus.ANSWERING, alice.status());
    }

    @Test
    void characterGddStreakExampleTable() {
        Match match = MockQuestions.startedMatch();
        List<String> attacks = new ArrayList<>();
        List<Integer> streaks = new ArrayList<>();

        String[] answers = {correct(1), correct(2), correct(3), correct(4), wrong(5)};
        for (int n = 1; n <= 5; n++) {
            attacks.addAll(ScoringAndStreakTest.attackKinds(match.submitAnswer("r" + n, ALICE, n, answers[n - 1], at(n * 1_000L))));
            streaks.add(match.player(ALICE).correctStreak());
        }
        match.advanceTime(at(8_000));
        attacks.addAll(ScoringAndStreakTest.attackKinds(match.submitAnswer("r6", ALICE, 6, correct(6), at(9_000))));
        streaks.add(match.player(ALICE).correctStreak());

        assertEquals(List.of("BASIC", "BASIC", "ULTIMATE", "BASIC", "BASIC"), attacks);
        assertEquals(List.of(1, 2, 0, 1, 0, 1), streaks);
    }

    @Test
    void penaltiesAndAttacksOfOnePlayerNeverBlockTheOpponent() {
        Match match = MockQuestions.startedMatch();
        match.submitAnswer("a1", ALICE, 1, wrong(1), at(1_000));
        match.submitAnswer("a2", BOB, 1, correct(1), at(1_100));

        match.submitAnswer("b2", BOB, 2, correct(2), at(1_200));

        assertEquals(2, match.player(BOB).correctCount());
        assertEquals(PlayerStatus.ANSWERING, match.player(BOB).status());
    }
}
