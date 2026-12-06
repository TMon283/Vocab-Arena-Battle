package com.vocabarena.room.web;

import com.vocabarena.identity.Account;
import com.vocabarena.identity.web.AccountService;
import com.vocabarena.room.Room;
import com.vocabarena.room.RoomConfig;
import com.vocabarena.room.RoomException;
import com.vocabarena.room.RoomRegistry;
import com.vocabarena.vocabulary.jdbc.VocabularyRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class RoomService {

    /** Thrown when a signed-in account has no nickname/avatar yet (ADR-004 §2). */
    public static class ProfileRequiredException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private final RoomRegistry rooms = new RoomRegistry(new SecureRandom());
    private final AccountService accounts;
    private final VocabularyRepository vocabulary;

    public RoomService(AccountService accounts, VocabularyRepository vocabulary) {
        this.accounts = accounts;
        this.vocabulary = vocabulary;
    }

    public Room create(UUID host, RoomConfig config) {
        requireProfile(host);
        return rooms.create(host, playable(config), Instant.now());
    }

    public Room join(UUID account, String code) {
        requireProfile(account);
        return rooms.join(code, account, Instant.now());
    }

    public Room current(UUID account) {
        return rooms.current(account, Instant.now()).orElseThrow(() -> new RoomException(RoomException.Reason.NOT_FOUND));
    }

    public Room configure(UUID account, RoomConfig config) {
        Room room = current(account);
        room.configure(account, playable(config), Instant.now());
        return room;
    }

    public Room ready(UUID account, boolean ready) {
        Room room = current(account);
        room.setReady(account, ready, Instant.now());
        return room;
    }

    public Room removeGuest(UUID account) {
        Room room = current(account);
        room.removeGuest(account, Instant.now());
        return room;
    }

    public void leave(UUID account) {
        rooms.leave(account, Instant.now());
    }

    public Account account(UUID id) {
        return accounts.get(id);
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
