package com.vocabarena.room;

import com.vocabarena.identity.AttemptLimiter;
import com.vocabarena.room.RoomException.Reason;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

/**
 * All open rooms (ADR-004). One room per account; expired rooms are closed on every call.
 * shortcut: in memory, one backend instance; move to Redis/PostgreSQL when running more than one instance.
 */
public final class RoomRegistry {

    static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"; // no 0/O, 1/I/L

    private final Random random;
    private final Map<String, Room> rooms = new HashMap<>();
    private final AttemptLimiter wrongCodes = new AttemptLimiter(10, Duration.ofMinutes(5));

    /** @param random use {@code SecureRandom} in production so codes cannot be predicted */
    public RoomRegistry(Random random) {
        this.random = random;
    }

    public synchronized Room create(UUID host, RoomConfig config, Instant now) {
        closeExpired(now);
        requireNoMatch(host);
        leave(host, now);
        String code;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
            code = sb.toString();
        } while (rooms.containsKey(code));
        Room room = new Room(code, host, config, now);
        rooms.put(code, room);
        return room;
    }

    public synchronized Room join(String typedCode, UUID account, Instant now) {
        closeExpired(now);
        String key = account.toString();
        if (wrongCodes.isBlocked(key, now)) {
            throw new RoomException(Reason.TOO_MANY_ATTEMPTS);
        }
        requireNoMatch(account); // checked first: a failed leave must not leave the account in two rooms
        Room room = rooms.get(normalize(typedCode));
        if (room == null) {
            wrongCodes.recordFailure(key, now);
            throw new RoomException(Reason.NOT_FOUND);
        }
        room.join(account, now); // throws FULL / REMOVED before the account leaves its old room
        rooms.values().stream().filter(r -> r != room).forEach(r -> r.leave(account, now));
        rooms.values().removeIf(r -> r.state() == Room.State.CLOSED);
        return room;
    }

    public synchronized void leave(UUID account, Instant now) {
        requireNoMatch(account);
        rooms.values().forEach(r -> r.leave(account, now));
        rooms.values().removeIf(r -> r.state() == Room.State.CLOSED);
    }

    public synchronized Optional<Room> current(UUID account, Instant now) {
        closeExpired(now);
        return rooms.values().stream().filter(r -> r.isMember(account)).findFirst();
    }

    private void requireNoMatch(UUID account) {
        if (rooms.values().stream().anyMatch(r -> r.isMember(account) && r.inMatch())) {
            throw new RoomException(Reason.IN_MATCH);
        }
    }

    private void closeExpired(Instant now) {
        rooms.values().removeIf(r -> r.closeIfExpired(now));
    }

    static String normalize(String typed) {
        return typed == null ? "" : typed.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }
}
