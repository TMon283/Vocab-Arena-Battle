package com.vocabarena.battle.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Character GDD v1.0 §7: pick, LOCK IN, mirror matches allowed; owner decision 2026-12-07: auto-lock after 30 s. */
class CharacterSelectionTest {

    static final Instant T0 = Instant.parse("2026-12-07T12:00:00Z");
    static final Set<String> ROSTER = Set.of("akira", "yuna", "ren", "sora");

    static CharacterSelection selection() {
        return new CharacterSelection(ROSTER, List.of("a", "b"), T0.plus(CharacterSelection.TIME_LIMIT));
    }

    @Test
    void bothLockInEarlyAndTheSameCharacterIsAllowed() {
        CharacterSelection s = selection();
        assertTrue(s.lock("a", "akira", T0));
        assertFalse(s.allLocked());
        assertTrue(s.lock("b", "akira", T0), "mirror match");
        assertTrue(s.allLocked());
        assertEquals("akira", s.character("b"));
    }

    @Test
    void unknownCharactersAndChangesAfterLockInAreRefused() {
        CharacterSelection s = selection();
        assertFalse(s.pick("a", "goku", T0), "only the roster whitelist");
        assertFalse(s.lock("a", null, T0));
        assertFalse(s.pick("x", "yuna", T0), "not a player");
        s.lock("a", "yuna", T0);
        assertFalse(s.pick("a", "ren", T0));
        assertFalse(s.lock("a", "ren", T0));
        assertEquals("yuna", s.character("a"));
    }

    @Test
    void afterThirtySecondsAPickedCharacterIsLockedAndNobodyWaitsForever() {
        CharacterSelection s = selection();
        s.pick("a", "ren", T0);
        assertFalse(s.resolve(T0.plus(Duration.ofSeconds(29)), new Random(1)));

        assertTrue(s.resolve(T0.plus(Duration.ofSeconds(31)), new Random(1)));
        assertEquals("ren", s.character("a"), "the highlighted character");
        assertTrue(ROSTER.contains(s.character("b")), "no pick at all: a random one from the roster");
        assertFalse(s.lock("b", "akira", T0.plus(Duration.ofSeconds(32))), "too late to change");
    }
}
