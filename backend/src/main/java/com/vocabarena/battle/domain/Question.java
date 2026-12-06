package com.vocabarena.battle.domain;

import java.util.HashSet;
import java.util.List;

/** One multiple-choice question snapshot. Option ids are stable so per-player shuffling cannot change grading. */
public record Question(String id, List<String> optionIds, String correctOptionId) {

    public Question {
        optionIds = List.copyOf(optionIds);
        if (new HashSet<>(optionIds).size() != optionIds.size()) {
            throw new IllegalArgumentException("duplicate option ids in " + id);
        }
        if (!optionIds.contains(correctOptionId)) {
            throw new IllegalArgumentException("correct option is not among the options of " + id);
        }
    }
}
