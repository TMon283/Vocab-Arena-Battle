package com.vocabarena.battle.domain;

import static com.vocabarena.battle.domain.MockQuestions.ALICE;
import static com.vocabarena.battle.domain.MockQuestions.at;
import static com.vocabarena.battle.domain.MockQuestions.correct;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScoringAndStreakTest {

    @Test
    void correctAnswerScoresOneTriggersBasicAttackAndOpensNextQuestionImmediately() {
        Match match = MockQuestions.startedMatch();

        List<BattleEvent> events = match.submitAnswer("r1", ALICE, 1, correct(1), at(2_000));

        assertEquals(List.of(
                new BattleEvent.AnswerRecorded(ALICE, 1, "q1", AnswerOutcome.CORRECT, correct(1), correct(1),
                        at(2_000), Duration.ofMillis(2_000)),
                new BattleEvent.BasicAttack(ALICE, 1),
                new BattleEvent.QuestionOpened(ALICE, 2, "q2", at(2_000), at(14_000))), events);
        PlayerSnapshot alice = match.player(ALICE);
        assertEquals(1, alice.correctCount());
        assertEquals(1, alice.correctStreak());
        assertEquals(2, alice.currentQuestion());
    }

    @Test
    void thirdConsecutiveCorrectAnswerTriggersUltimateInsteadOfBasicAndResetsStreak() {
        Match match = MockQuestions.startedMatch();
        match.submitAnswer("r1", ALICE, 1, correct(1), at(1_000));
        match.submitAnswer("r2", ALICE, 2, correct(2), at(2_000));

        List<BattleEvent> third = match.submitAnswer("r3", ALICE, 3, correct(3), at(3_000));

        assertTrue(third.contains(new BattleEvent.UltimateAttack(ALICE, 3)));
        assertTrue(third.stream().noneMatch(BattleEvent.BasicAttack.class::isInstance), "Ultimate replaces Basic");
        PlayerSnapshot alice = match.player(ALICE);
        assertEquals(0, alice.correctStreak());
        assertEquals(3, alice.correctCount());
        assertEquals(1, alice.ultimateCount());
        assertEquals(2, alice.basicCount());
    }

    @Test
    void sixConsecutiveCorrectAnswersTriggerTwoUltimates() {
        Match match = MockQuestions.startedMatch();
        List<String> attacks = new ArrayList<>();

        for (int n = 1; n <= 6; n++) {
            attacks.addAll(attackKinds(match.submitAnswer("r" + n, ALICE, n, correct(n), at(n * 1_000L))));
        }

        assertEquals(List.of("BASIC", "BASIC", "ULTIMATE", "BASIC", "BASIC", "ULTIMATE"), attacks);
        assertEquals(6, match.player(ALICE).longestCorrectStreak());
    }

    static List<String> attackKinds(List<BattleEvent> events) {
        List<String> kinds = new ArrayList<>();
        for (BattleEvent e : events) {
            if (e instanceof BattleEvent.BasicAttack) {
                kinds.add("BASIC");
            } else if (e instanceof BattleEvent.UltimateAttack) {
                kinds.add("ULTIMATE");
            }
        }
        return kinds;
    }
}
