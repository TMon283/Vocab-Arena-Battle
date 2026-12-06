package com.vocabarena.battle.domain;

public enum RejectReason {
    MATCH_NOT_IN_PROGRESS,
    UNKNOWN_PLAYER,
    PLAYER_STUNNED,
    PLAYER_COMPLETED,
    NOT_CURRENT_QUESTION,
    UNKNOWN_OPTION,
    ANSWER_TOO_LATE
}
