package com.vocabarena.room;

import com.vocabarena.question.TranslationDirection;
import com.vocabarena.vocabulary.CefrLevel;

/** What the host chose (ADR-004 §4, ADR-009). Validated against playable vocabulary by the service. */
public record RoomConfig(String topic, CefrLevel level, TranslationDirection direction) {
}
