package com.vocabarena.battle.domain;

import java.time.Duration;
import java.time.Instant;

/** Domain events returned by {@link Match}. The realtime gateway maps them to wire messages (ADR-011). */
public sealed interface BattleEvent {

    record BattleStarted(Instant at) implements BattleEvent {
    }

    record QuestionOpened(String playerId, int questionNumber, String questionId, Instant openedAt,
                          Instant deadline) implements BattleEvent {
    }

    /** Private feedback for the answering player; reveals the correct option of the closed question only. */
    record AnswerRecorded(String playerId, int questionNumber, String questionId, AnswerOutcome outcome,
                          String selectedOptionId, String correctOptionId, Instant recordedAt,
                          Duration answerTime) implements BattleEvent {
    }

    record BasicAttack(String playerId, int questionNumber) implements BattleEvent {
    }

    record UltimateAttack(String playerId, int questionNumber) implements BattleEvent {
    }

    record StunStarted(String playerId, int questionNumber, Instant startedAt, Instant endsAt) implements BattleEvent {
    }

    record StunEnded(String playerId, Instant at) implements BattleEvent {
    }

    /** A command that broke a battle rule. It changes nothing; it is sent privately to the submitting player. */
    record AnswerRejected(String playerId, int questionNumber, String requestId, RejectReason reason)
            implements BattleEvent {
    }

    /** Completion time runs from battle start to the recorded result of the last question (ADR-012). */
    record PlayerCompleted(String playerId, Instant completedAt, Duration completionTime) implements BattleEvent {
    }

    record MatchResolved(MatchResult result, Instant at) implements BattleEvent {
    }
}
