package com.vocabarena.room.web;

import com.vocabarena.battle.web.BattleService;
import com.vocabarena.identity.Account;
import com.vocabarena.identity.web.AccountService;
import com.vocabarena.question.QuizQuestion;
import com.vocabarena.question.TranslationDirection;
import com.vocabarena.room.Room;
import com.vocabarena.room.RoomConfig;
import com.vocabarena.room.RoomException;
import com.vocabarena.room.RoomRegistry;
import com.vocabarena.vocabulary.CefrLevel;
import com.vocabarena.vocabulary.jdbc.VocabularyRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Service
public class RoomService {

    /** Thrown when a signed-in account has no nickname/avatar yet (ADR-004 §2). */
    public static class ProfileRequiredException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    public record PlayerView(String nickname, String avatarKey, boolean ready) {
    }

    /** What one player sees of a room. Never contains account ids. */
    public record RoomView(String code, Room.State state, String you, PlayerView host, PlayerView guest, String topic,
                           CefrLevel level, TranslationDirection direction, boolean bothReady) {
    }

    /** Published after every room change; the realtime gateway pushes the new state to these accounts. */
    public record RoomsChanged(Set<UUID> accounts) {
    }

    private final RoomRegistry rooms = new RoomRegistry(new SecureRandom());
    private final AccountService accounts;
    private final VocabularyRepository vocabulary;
    private final ApplicationEventPublisher events;
    private final BattleService battles;

    public RoomService(AccountService accounts, VocabularyRepository vocabulary, ApplicationEventPublisher events,
                       BattleService battles) {
        this.accounts = accounts;
        this.vocabulary = vocabulary;
        this.events = events;
        this.battles = battles;
    }

    public RoomView create(UUID host, RoomConfig config) {
        requireProfile(host);
        RoomConfig playable = playable(config);
        return change(host, () -> rooms.create(host, playable, Instant.now()));
    }

    public RoomView join(UUID account, String code) {
        requireProfile(account);
        return change(account, () -> rooms.join(code, account, Instant.now()));
    }

    public RoomView current(UUID account) {
        return view(currentRoom(account), account);
    }

    /** The account's room as it sees it, or empty when it is not in a room. */
    public Optional<RoomView> viewFor(UUID account) {
        return rooms.current(account, Instant.now()).map(room -> view(room, account));
    }

    public RoomView configure(UUID account, RoomConfig config) {
        RoomConfig playable = playable(config);
        return change(account, () -> {
            Room room = currentRoom(account);
            room.configure(account, playable, Instant.now());
            return room;
        });
    }

    public RoomView ready(UUID account, boolean ready) {
        return change(account, () -> {
            Room room = currentRoom(account);
            room.setReady(account, ready, Instant.now());
            if (room.bothReady()) {
                List<QuizQuestion> questions = battles.questionsFor(room.config()); // throws before the room enters IN_MATCH
                if (room.startMatch(Instant.now())) {
                    battles.start(room.host(), room.guest(), room.config(), questions, Instant.now());
                }
            }
            return room;
        });
    }

    public RoomView removeGuest(UUID account) {
        return change(account, () -> {
            Room room = currentRoom(account);
            room.removeGuest(account, Instant.now());
            return room;
        });
    }

    public void leave(UUID account) {
        change(account, () -> {
            rooms.leave(account, Instant.now());
            return null;
        });
    }

    /** The match result is known: the room goes to AFTER_MATCH, where both can ready up for a rematch. */
    @EventListener
    public void onMatchFinished(BattleService.MatchFinished finished) {
        rooms.current(finished.host(), Instant.now()).ifPresent(room -> room.finishMatch(Instant.now()));
        events.publishEvent(new RoomsChanged(Set.of(finished.host(), finished.guest())));
    }

    /** Runs a room operation, then tells everyone who was or is now in the touched rooms. */
    private RoomView change(UUID me, Supplier<Room> operation) {
        Set<UUID> affected = new HashSet<>();
        affected.add(me);
        rooms.current(me, Instant.now()).ifPresent(room -> addMembers(affected, room));
        Room room = operation.get();
        if (room != null) {
            addMembers(affected, room);
        }
        events.publishEvent(new RoomsChanged(affected));
        return room == null ? null : view(room, me);
    }

    private static void addMembers(Set<UUID> into, Room room) {
        if (room.host() != null) {
            into.add(room.host());
        }
        if (room.guest() != null) {
            into.add(room.guest());
        }
    }

    private Room currentRoom(UUID account) {
        return rooms.current(account, Instant.now())
                .orElseThrow(() -> new RoomException(RoomException.Reason.NOT_FOUND));
    }

    private RoomView view(Room room, UUID me) {
        UUID host = room.host();
        UUID guest = room.guest();
        RoomConfig c = room.config();
        return new RoomView(room.code(), room.state(), me.equals(host) ? "HOST" : "GUEST", player(room, host),
                guest == null ? null : player(room, guest), c.topic(), c.level(), c.direction(), room.bothReady());
    }

    private PlayerView player(Room room, UUID id) {
        Account a = accounts.get(id);
        return new PlayerView(a.nickname(), a.avatarKey(), room.isReady(id));
    }

    private void requireProfile(UUID account) {
        if (accounts.get(account).needsProfile()) {
            throw new ProfileRequiredException();
        }
    }

    /** Same groups as solo practice: only topic × level groups that can fill a quiz (ADR-005). */
    private RoomConfig playable(RoomConfig config) {
        if (config == null || config.topic() == null || config.level() == null || config.direction() == null
                || vocabulary.findPlayableBuckets(15).stream().noneMatch(
                        b -> b.topic().equals(config.topic()) && b.level() == config.level())) {
            throw new IllegalArgumentException("topic, level and direction must name a playable group");
        }
        return config;
    }
}
