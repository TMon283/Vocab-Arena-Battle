package com.vocabarena.vocabulary;

import java.util.List;

/**
 * One curated word. {@code vietnameseMeanings} lists every accepted meaning; the first one is shown to players.
 * All accepted meanings are used to keep ambiguous wrong options out of quizzes.
 */
public record VocabularyItem(String id, String english, List<String> vietnameseMeanings, CefrLevel level,
                             String topic) {

    public VocabularyItem {
        vietnameseMeanings = List.copyOf(vietnameseMeanings);
        if (id.isBlank() || english.isBlank() || vietnameseMeanings.isEmpty()
                || vietnameseMeanings.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("vocabulary item needs an id, an English word and a meaning: " + id);
        }
    }
}
