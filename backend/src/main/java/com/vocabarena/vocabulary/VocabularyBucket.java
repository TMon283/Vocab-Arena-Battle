package com.vocabarena.vocabulary;

/** A topic × level group of published words that a quiz can be built from. */
public record VocabularyBucket(String topic, CefrLevel level, int wordCount) {
}
