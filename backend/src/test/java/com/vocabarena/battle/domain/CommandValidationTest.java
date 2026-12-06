package com.vocabarena.battle.domain;

import static com.vocabarena.battle.domain.MockQuestions.ALICE;
import static com.vocabarena.battle.domain.MockQuestions.at;
import static com.vocabarena.battle.domain.MockQuestions.correct;
import static com.vocabarena.battle.domain.MockQuestions.wrong;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CommandValidationTest {

    @Test
    void answerBeforeTheMatchStartsIsRejected() {
        Match match = MockQuestions.newMatch();

        assertRejected(match.submitAnswer("r1", ALICE, 1, correct(1), at(0)), RejectReason.MATCH_NOT_IN_PROGRESS);
    }

    @Test
    void answerFromSomeoneOutsideTheMatchIsRejected() {
        Match match = MockQuestions.startedMatch();

        assertRejected(match.submitAnswer("r1", "mallory", 1, correct(1), at(1_000)), RejectReason.UNKNOWN_PLAYER);
    }

    @Test
    void answerDuringStunIsRejectedWithoutPenalty() {
        Match match = MockQuestions.startedMatch();
        match.submitAnswer("r1", ALICE, 1, wrong(1), at(1_000));

        assertRejected(match.submitAnswer("r2", ALICE, 2, correct(2), at(2_000)), RejectReason.PLAYER_STUNNED);
        assertEquals(1, match.player(ALICE).wrongCount());
        assertEquals(0, match.player(ALICE).correctCount());
    }

    @Test
    void answerForAQuestionThatIsNotOpenIsRejected() {
        Match match = MockQuestions.startedMatch();

        assertRejected(match.submitAnswer("r1", ALICE, 2, correct(2), at(1_000)), RejectReason.NOT_CURRENT_QUESTION);
    }

    @Test
    void anAlreadyRecordedQuestionCannotBeAnsweredAgain() {
        Match match = MockQuestions.startedMatch();
        match.submitAnswer("r1", ALICE, 1, correct(1), at(1_000));

        assertRejected(match.submitAnswer("r2", ALICE, 1, correct(1), at(1_500)), RejectReason.NOT_CURRENT_QUESTION);
        assertEquals(1, match.player(ALICE).correctCount());
    }

    @Test
    void optionThatDoesNotBelongToTheQuestionIsRejectedWithoutPenalty() {
        Match match = MockQuestions.startedMatch();

        assertRejected(match.submitAnswer("r1", ALICE, 1, "q9-a", at(1_000)), RejectReason.UNKNOWN_OPTION);
        assertEquals(PlayerStatus.ANSWERING, match.player(ALICE).status());
        assertEquals(0, match.player(ALICE).wrongCount());
    }

    @Test
    void answerAfterTheDeadlineIsRejectedAndTheTimeoutEventsAreStillReturned() {
        Match match = MockQuestions.startedMatch();

        List<BattleEvent> events = match.submitAnswer("r1", ALICE, 1, correct(1), at(12_001));

        assertRejected(events, RejectReason.ANSWER_TOO_LATE);
        assertTrue(events.stream().anyMatch(e -> e instanceof BattleEvent.AnswerRecorded a
                && a.playerId().equals(ALICE) && a.outcome() == AnswerOutcome.TIMEOUT));
        assertEquals(1, match.player(ALICE).timeoutCount());
        assertEquals(0, match.player(ALICE).correctCount());
    }

    @Test
    void answerExactlyAtTheDeadlineIsAccepted() {
        Match match = MockQuestions.startedMatch();

        match.submitAnswer("r1", ALICE, 1, correct(1), at(12_000));

        assertEquals(1, match.player(ALICE).correctCount());
        assertEquals(0, match.player(ALICE).timeoutCount());
    }

    static void assertRejected(List<BattleEvent> events, RejectReason reason) {
        BattleEvent.AnswerRejected rejected = events.stream().filter(BattleEvent.AnswerRejected.class::isInstance)
                .map(BattleEvent.AnswerRejected.class::cast).findFirst()
                .orElseThrow(() -> new AssertionError("expected AnswerRejected but got " + events));
        assertEquals(reason, rejected.reason());
    }
}
