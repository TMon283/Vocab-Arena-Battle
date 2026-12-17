package com.vocabarena.battle.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vocabarena.TestcontainersConfiguration;
import com.vocabarena.battle.domain.MatchStatus;
import com.vocabarena.battle.domain.PlayerStatus;
import com.vocabarena.identity.web.AccountService;
import com.vocabarena.question.QuizOption;
import com.vocabarena.question.TranslationDirection;
import com.vocabarena.room.Room;
import com.vocabarena.room.RoomConfig;
import com.vocabarena.room.RoomException;
import com.vocabarena.room.web.RoomService;
import com.vocabarena.vocabulary.CefrLevel;
import com.vocabarena.vocabulary.VocabularyItem;
import com.vocabarena.vocabulary.jdbc.VocabularyRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/** M5.1: two players ready up in a room, play all 15 questions on the server clock, and the result is stored. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BattleIntegrationTest {

    static final RoomConfig FIXTURE = new RoomConfig("test-fixture", CefrLevel.A1, TranslationDirection.EN_TO_VI);

    @Autowired
    AccountService accounts;
    @Autowired
    RoomService rooms;
    @Autowired
    BattleService battles;
    @Autowired
    VocabularyRepository vocabulary;
    @Autowired
    JdbcClient jdbc;

    @Test
    void aFullMatchEndsInAfterMatchWithTheResultAndEveryAnswerStored() throws Throwable {
        UUID host = player("Chủ");
        UUID guest = player("Khách");
        String code = rooms.create(host, FIXTURE).code();
        rooms.join(guest, code);
        rooms.ready(host, true);
        assertEquals(Room.State.IN_MATCH, rooms.ready(guest, true).state());
        battles.selectCharacter(host, "akira", true);
        battles.selectCharacter(guest, "akira", true); // mirror match is allowed (Character GDD §7.2)
        assertEquals(RoomException.Reason.IN_MATCH,
                assertThrows(RoomException.class, () -> rooms.leave(guest)).reason(),
                "ADR-003: no leaving during a match");

        Map<String, List<String>> meanings = vocabulary.findPublished("test-fixture", CefrLevel.A1).stream()
                .collect(Collectors.toMap(VocabularyItem::english, VocabularyItem::vietnameseMeanings));
        Map<UUID, List<String>> seen = Map.of(host, new ArrayList<>(), guest, new ArrayList<>());
        for (int n = 1; n <= 15; n++) {
            seen.get(host).add(answer(host, n, meanings, true));
            seen.get(guest).add(answer(guest, n, meanings, n != 7)); // one wrong answer: 3 s stun, then question 8
        }
        assertEquals(new HashSet<>(seen.get(host)), new HashSet<>(seen.get(guest)), "ADR-022: same question set");
        assertNotEquals(seen.get(host), seen.get(guest), "ADR-022: each player has their own order");

        waitUntil(() -> rooms.current(host).state() == Room.State.AFTER_MATCH);
        UUID matchId = jdbc.sql("SELECT m.id FROM matches m JOIN match_players p ON p.match_id = m.id "
                + "WHERE p.account_id = :host").param("host", host).query(UUID.class).single();
        assertEquals(host, jdbc.sql("SELECT winner_id FROM matches WHERE id = :id").param("id", matchId)
                .query(UUID.class).single());
        assertEquals(15, count("SELECT count(*) FROM match_questions WHERE match_id = :id", matchId));
        assertEquals(30, count("SELECT count(*) FROM match_answers WHERE match_id = :id", matchId));
        assertEquals(1, count("SELECT count(*) FROM match_answers WHERE match_id = :id AND outcome <> 'CORRECT'",
                matchId));
        assertTrue(battles.snapshot(host).isEmpty());
        assertEquals(2, count("SELECT count(*) FROM match_players WHERE match_id = :id AND character_code = 'akira'",
                matchId), "the locked character is stored with the match");

        rooms.ready(host, true);
        assertEquals(Room.State.IN_MATCH, rooms.ready(guest, true).state(), "rematch in the same room");
    }

    /** Waits for question {@code n}, picks the right (or a wrong) option by its text; returns the prompt. */
    private String answer(UUID account, int n, Map<String, List<String>> meanings, boolean right) throws Throwable {
        waitUntil(() -> battles.snapshot(account).map(s -> s.status() == MatchStatus.IN_PROGRESS
                && s.yourStatus() == PlayerStatus.ANSWERING && s.question().number() == n).orElse(false));
        BattleService.QuestionView q = battles.snapshot(account).orElseThrow().question();
        assertNull(battles.snapshot(account).orElseThrow().stunEndsAt());
        List<String> correct = meanings.get(q.prompt());
        QuizOption pick = q.options().stream().filter(o -> correct.contains(o.text()) == right).findFirst()
                .orElseThrow();
        battles.submit(account, UUID.randomUUID().toString(), n, pick.id());
        return q.prompt();
    }

    private UUID player(String nickname) {
        String login = "b" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return accounts.register(login, "secret-pass-1", nickname, "avatar-4").id();
    }

    private long count(String sql, UUID matchId) {
        return jdbc.sql(sql).param("id", matchId).query(Long.class).single();
    }

    private static void waitUntil(java.util.function.BooleanSupplier condition) throws InterruptedException {
        Instant giveUp = Instant.now().plus(Duration.ofSeconds(20));
        while (!condition.getAsBoolean()) {
            assertTrue(Instant.now().isBefore(giveUp), "timed out waiting");
            Thread.sleep(50);
        }
    }
}
