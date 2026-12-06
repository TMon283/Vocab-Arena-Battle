package com.vocabarena.battle.domain;

import java.time.Duration;

/** Match rules, frozen when a match is created (Battle GDD v1.0 §2). */
public record BattleConfig(int questionCount, int optionsPerQuestion, Duration answerTime, Duration stunDuration,
                           int ultimateStreak) {

    public static final BattleConfig DEFAULT =
            new BattleConfig(15, 4, Duration.ofSeconds(12), Duration.ofSeconds(3), 3);

    public BattleConfig {
        if (questionCount < 1 || optionsPerQuestion < 2 || ultimateStreak < 1
                || answerTime.isNegative() || answerTime.isZero() || stunDuration.isNegative()) {
            throw new IllegalArgumentException("invalid battle config");
        }
    }
}
