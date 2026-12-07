package com.vocabarena.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vocabarena.question.TranslationDirection;
import com.vocabarena.vocabulary.CefrLevel;
import java.time.Duration;
import java.time.Instant;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RoomTest {

    static final Instant T0 = Instant.parse("2026-12-07T12:00:00Z");
    static final UUID HOST = UUID.randomUUID();
    static final UUID GUEST = UUID.randomUUID();
    static final UUID OTHER = UUID.randomUUID();
    static final RoomConfig FOOD = new RoomConfig("food", CefrLevel.A1, TranslationDirection.EN_TO_VI);

    static RoomRegistry registry() {
        return new RoomRegistry(new Random(1));
    }

    static RoomException.Reason reason(Runnable r) {
        return assertThrows(RoomException.class, r::run).reason();
    }

    @Test
    void codesAreSixCharactersWithoutLookAlikesAndJoinIgnoresCaseSpacesAndDashes() {
        RoomRegistry rooms = registry();
        Room room = rooms.create(HOST, FOOD, T0);

        assertTrue(room.code().matches("[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{6}"), room.code());
        String typed = " " + room.code().substring(0, 3).toLowerCase() + "-" + room.code().substring(3) + " ";
        assertEquals(room.code(), rooms.join(typed, GUEST, T0).code());
    }

    @Test
    void roomHoldsTwoPlayersAndAThirdIsTurnedAway() {
        RoomRegistry rooms = registry();
        Room room = rooms.create(HOST, FOOD, T0);
        rooms.join(room.code(), GUEST, T0);

        assertEquals(Room.State.FULL, room.state());
        assertEquals(RoomException.Reason.FULL, reason(() -> rooms.join(room.code(), OTHER, T0)));
    }

    @Test
    void unknownCodeIsNotFoundAndTenWrongCodesBlockJoiningForFiveMinutes() {
        RoomRegistry rooms = registry();
        Room room = rooms.create(HOST, FOOD, T0);
        for (int i = 0; i < 10; i++) {
            assertEquals(RoomException.Reason.NOT_FOUND, reason(() -> rooms.join("ZZZZZZ", GUEST, T0)));
        }

        assertEquals(RoomException.Reason.TOO_MANY_ATTEMPTS, reason(() -> rooms.join(room.code(), GUEST, T0)));
        assertEquals(room.code(), rooms.join(room.code(), GUEST, T0.plus(Duration.ofMinutes(6))).code());
    }

    @Test
    void anAccountIsInOneRoomAtATime() {
        RoomRegistry rooms = registry();
        Room first = rooms.create(HOST, FOOD, T0);
        rooms.join(first.code(), GUEST, T0);

        Room second = rooms.create(GUEST, FOOD, T0);

        assertNull(first.guest(), "creating a room leaves the previous one");
        assertEquals(second, rooms.current(GUEST, T0).orElseThrow());
    }

    @Test
    void onlyTheHostConfiguresAndAnyChangeClearsBothReadyFlags() {
        RoomRegistry rooms = registry();
        Room room = rooms.create(HOST, FOOD, T0);
        rooms.join(room.code(), GUEST, T0);
        room.setReady(HOST, true, T0);
        room.setReady(GUEST, true, T0);
        assertTrue(room.bothReady());

        assertEquals(RoomException.Reason.NOT_HOST, reason(() -> room.configure(GUEST, FOOD, T0)));
        room.configure(HOST, new RoomConfig("food", CefrLevel.A2, TranslationDirection.VI_TO_EN), T0);

        assertFalse(room.isReady(HOST));
        assertFalse(room.isReady(GUEST));
        assertEquals(CefrLevel.A2, room.config().level());
    }

    @Test
    void whenTheHostLeavesTheGuestBecomesHostAndAnEmptyRoomCloses() {
        RoomRegistry rooms = registry();
        Room room = rooms.create(HOST, FOOD, T0);
        rooms.join(room.code(), GUEST, T0);

        rooms.leave(HOST, T0);
        assertEquals(GUEST, room.host());
        assertEquals(Room.State.OPEN, room.state());

        rooms.leave(GUEST, T0);
        assertEquals(Room.State.CLOSED, room.state());
        assertEquals(RoomException.Reason.NOT_FOUND, reason(() -> rooms.join(room.code(), OTHER, T0)));
    }

    @Test
    void theHostCanRemoveTheGuestWhoThenCannotRejoin() {
        RoomRegistry rooms = registry();
        Room room = rooms.create(HOST, FOOD, T0);
        rooms.join(room.code(), GUEST, T0);

        assertEquals(RoomException.Reason.NOT_HOST, reason(() -> room.removeGuest(GUEST, T0)));
        room.removeGuest(HOST, T0);

        assertNull(room.guest());
        assertEquals(RoomException.Reason.REMOVED, reason(() -> rooms.join(room.code(), GUEST, T0)));
        assertTrue(rooms.current(GUEST, T0).isEmpty());
    }

    @Test
    void idleRoomsCloseAfterFifteenOrThirtyMinutes() {
        RoomRegistry rooms = registry();
        Room open = rooms.create(HOST, FOOD, T0);
        Room full = rooms.create(OTHER, FOOD, T0);
        rooms.join(full.code(), GUEST, T0);

        rooms.current(HOST, T0.plus(Duration.ofMinutes(16)));
        assertEquals(Room.State.CLOSED, open.state());
        assertEquals(Room.State.FULL, full.state());

        full.setReady(GUEST, true, T0.plus(Duration.ofMinutes(20))); // activity resets the clock
        rooms.current(GUEST, T0.plus(Duration.ofMinutes(49)));
        assertEquals(Room.State.FULL, full.state());
        rooms.current(GUEST, T0.plus(Duration.ofMinutes(51)));
        assertEquals(Room.State.CLOSED, full.state());
    }

    @Test
    void readyNeedsTwoPlayers() {
        Room room = registry().create(HOST, FOOD, T0);

        assertEquals(RoomException.Reason.NOT_FULL, reason(() -> room.setReady(HOST, true, T0)));
    }

    static Room readyRoom(RoomRegistry rooms) {
        Room room = rooms.create(HOST, FOOD, T0);
        rooms.join(room.code(), GUEST, T0);
        room.setReady(HOST, true, T0);
        room.setReady(GUEST, true, T0);
        return room;
    }

    @Test
    void bothReadyStartsOneMatchAndNothingChangesSeatsOrConfigDuringIt() {
        RoomRegistry rooms = registry();
        Room room = readyRoom(rooms);

        assertTrue(room.startMatch(T0));
        assertFalse(room.startMatch(T0), "only one caller starts the match");
        assertEquals(Room.State.IN_MATCH, room.state());
        assertFalse(room.isReady(HOST) || room.isReady(GUEST), "ready flags are spent on the match");

        RoomException.Reason inMatch = RoomException.Reason.IN_MATCH;
        assertEquals(inMatch, reason(() -> room.configure(HOST, FOOD, T0)));
        assertEquals(inMatch, reason(() -> room.setReady(GUEST, true, T0)));
        assertEquals(inMatch, reason(() -> room.removeGuest(HOST, T0)));
        assertEquals(inMatch, reason(() -> rooms.leave(GUEST, T0)));
        assertEquals(inMatch, reason(() -> rooms.create(GUEST, FOOD, T0)));
        Room other = rooms.create(OTHER, FOOD, T0);
        assertEquals(inMatch, reason(() -> rooms.join(other.code(), HOST, T0)));
        assertFalse(other.isMember(HOST));
        assertTrue(room.isMember(HOST) && room.isMember(GUEST));
        assertEquals(Room.State.IN_MATCH, rooms.current(HOST, T0.plus(Duration.ofHours(2))).orElseThrow().state(),
                "a running match never expires");
    }

    @Test
    void afterTheMatchBothReadyAgainStartsARematchAndAnIdleRoomClosesAfterTenMinutes() {
        RoomRegistry rooms = registry();
        Room room = readyRoom(rooms);
        room.startMatch(T0);
        room.finishMatch(T0);
        assertEquals(Room.State.AFTER_MATCH, room.state());

        room.setReady(HOST, true, T0);
        assertFalse(room.startMatch(T0), "needs both players");
        room.setReady(GUEST, true, T0);
        assertTrue(room.startMatch(T0), "rematch in the same room");

        room.finishMatch(T0);
        assertTrue(rooms.current(HOST, T0.plus(Duration.ofMinutes(9))).isPresent());
        assertTrue(rooms.current(HOST, T0.plus(Duration.ofMinutes(11))).isEmpty());
    }

    @Test
    void leavingAfterTheMatchHandsTheRoomToTheOtherPlayer() {
        RoomRegistry rooms = registry();
        Room room = readyRoom(rooms);
        room.startMatch(T0);
        room.finishMatch(T0);

        rooms.leave(HOST, T0);

        assertEquals(GUEST, room.host());
        assertEquals(Room.State.OPEN, room.state());
    }
}
