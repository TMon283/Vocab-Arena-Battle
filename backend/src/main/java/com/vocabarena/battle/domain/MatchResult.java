package com.vocabarena.battle.domain;

/** Final result. Battle GDD v1.0 §6.3: more correct answers, then lower completion time, else draw. */
public record MatchResult(Outcome outcome, String winnerId, String loserId) {

    public enum Outcome { WIN, DRAW }

    public static MatchResult win(String winnerId, String loserId) {
        return new MatchResult(Outcome.WIN, winnerId, loserId);
    }

    public static MatchResult draw() {
        return new MatchResult(Outcome.DRAW, null, null);
    }
}
