package com.vocabarena.battle.domain;

import static com.vocabarena.battle.domain.MockQuestions.ALICE;
import static com.vocabarena.battle.domain.MockQuestions.at;
import static com.vocabarena.battle.domain.MockQuestions.correct;
import static com.vocabarena.battle.domain.MockQuestions.wrong;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class IdempotencyAndRaceTest {

    @Test
    void duplicateRequestIdIsIgnoredAndScoresOnlyOnce() {
        Match match = MockQuestions.startedMatch();
        match.submitAnswer("r1", ALICE, 1, correct(1), at(1_000));

        List<BattleEvent> replay = match.submitAnswer("r1", ALICE, 1, correct(1), at(1_200));
        List<BattleEvent> replayWithOtherPayload = match.submitAnswer("r1", ALICE, 2, correct(2), at(1_300));

        assertEquals(List.of(), replay);
        assertEquals(List.of(), replayWithOtherPayload);
        assertEquals(1, match.player(ALICE).correctCount());
        assertEquals(2, match.player(ALICE).currentQuestion());
    }

    @Test
    void requestIdsAreScopedPerPlayer() {
        Match match = MockQuestions.startedMatch();
        match.submitAnswer("same", ALICE, 1, correct(1), at(1_000));

        match.submitAnswer("same", MockQuestions.BOB, 1, correct(1), at(1_100));

        assertEquals(1, match.player(MockQuestions.BOB).correctCount());
    }

    @Test
    void concurrentAnswersForTheSameQuestionRecordExactlyOneOutcome() throws Exception {
        for (int round = 0; round < 200; round++) {
            Match match = MockQuestions.startedMatch();
            race(() -> match.submitAnswer("x", ALICE, 1, correct(1), at(1_000)),
                 () -> match.submitAnswer("y", ALICE, 1, wrong(1), at(1_000)));

            assertEquals(1, answersFor(match, 1), "round " + round);
        }
    }

    @Test
    void answerRacingTheTimeoutRecordsExactlyOneOutcome() throws Exception {
        for (int round = 0; round < 200; round++) {
            Match match = MockQuestions.startedMatch();
            race(() -> match.submitAnswer("x", ALICE, 1, correct(1), at(12_000)),
                 () -> match.advanceTime(at(12_001)));

            assertEquals(1, answersFor(match, 1), "round " + round);
            PlayerSnapshot alice = match.player(ALICE);
            assertEquals(1, alice.correctCount() + alice.timeoutCount(), "round " + round);
        }
    }

    @Test
    void anOutOfOrderTimestampCannotMakeAnAnswerFasterThanTheQuestionItself() {
        Match match = MockQuestions.startedMatch();
        match.submitAnswer("r1", ALICE, 1, wrong(1), at(5_000)); // stun until 8s
        match.advanceTime(at(9_000));                            // q2 opened at 8s

        match.submitAnswer("r2", ALICE, 2, correct(2), at(7_900)); // stamped before q2 even opened

        BattleEvent.AnswerRecorded answer = match.player(ALICE).answers().get(1);
        assertEquals(at(9_000), answer.recordedAt(), "server time never moves backwards");
        assertEquals(java.time.Duration.ofSeconds(1), answer.answerTime());
    }

    @Test
    void readingAnUnknownPlayerFailsWithAClearError() {
        Match match = MockQuestions.startedMatch();

        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> match.player("mallory"));
    }

    private static long answersFor(Match match, int questionNumber) {
        return match.player(ALICE).answers().stream().filter(a -> a.questionNumber() == questionNumber).count();
    }

    private static void race(Runnable first, Runnable second) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch go = new CountDownLatch(1);
            Future<?> a = pool.submit(() -> { await(go); first.run(); });
            Future<?> b = pool.submit(() -> { await(go); second.run(); });
            go.countDown();
            a.get();
            b.get();
        } finally {
            pool.shutdownNow();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
