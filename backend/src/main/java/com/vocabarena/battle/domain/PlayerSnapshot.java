package com.vocabarena.battle.domain;

import java.time.Duration;
import java.util.List;

/** Read-only view of one player's authoritative progress. {@code completionTime} is null until completed. */
public record PlayerSnapshot(String playerId, PlayerStatus status, int currentQuestion, int correctCount,
                             int wrongCount, int timeoutCount, int correctStreak, int longestCorrectStreak,
                             int basicCount, int ultimateCount, Duration completionTime,
                             List<BattleEvent.AnswerRecorded> answers) {
}
