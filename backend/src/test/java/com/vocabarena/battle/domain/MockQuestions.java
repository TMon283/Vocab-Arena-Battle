package com.vocabarena.battle.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Test fixture: 15 mock questions, option "a" is always correct. Real vocabulary arrives in M3. */
final class MockQuestions {

    static final Instant T0 = Instant.parse("2026-12-06T12:00:00Z");
    static final String ALICE = "alice";
    static final String BOB = "bob";

    private MockQuestions() {
    }

    static List<Question> fifteen() {
        return list(15);
    }

    static List<Question> list(int count) {
        List<Question> questions = new ArrayList<>();
        for (int n = 1; n <= count; n++) {
            questions.add(new Question("q" + n, List.of(opt(n, "a"), opt(n, "b"), opt(n, "c"), opt(n, "d")), opt(n, "a")));
        }
        return questions;
    }

    static String correct(int n) {
        return opt(n, "a");
    }

    static String wrong(int n) {
        return opt(n, "b");
    }

    static Match newMatch() {
        return new Match(BattleConfig.DEFAULT, fifteen(), ALICE, BOB);
    }

    static Match startedMatch() {
        Match match = newMatch();
        match.start(T0);
        return match;
    }

    static Instant at(long millis) {
        return T0.plusMillis(millis);
    }

    private static String opt(int n, String letter) {
        return "q" + n + "-" + letter;
    }
}
