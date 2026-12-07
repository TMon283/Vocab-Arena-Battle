package com.vocabarena.room;

import com.vocabarena.room.RoomException.Reason;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** A private 1v1 room (ADR-004): lobby, match and rematch. Seats and config are frozen while a match runs (ADR-003). */
public final class Room {

    public enum State { OPEN, FULL, IN_MATCH, AFTER_MATCH, CLOSED }

    private final String code;
    private final Set<UUID> removed = new HashSet<>();
    private UUID host;
    private UUID guest;
    private RoomConfig config;
    private boolean hostReady;
    private boolean guestReady;
    private State state = State.OPEN;
    private Instant lastActivity;

    Room(String code, UUID host, RoomConfig config, Instant now) {
        this.code = code;
        this.host = host;
        this.config = config;
        this.lastActivity = now;
    }

    synchronized void join(UUID account, Instant now) {
        if (state == State.CLOSED) {
            throw new RoomException(Reason.NOT_FOUND);
        }
        if (removed.contains(account)) {
            throw new RoomException(Reason.REMOVED);
        }
        if (isMember(account)) {
            return;
        }
        if (guest != null) {
            throw new RoomException(Reason.FULL);
        }
        guest = account;
        state = State.FULL;
        lastActivity = now;
    }

    synchronized void leave(UUID account, Instant now) {
        if (isMember(account)) {
            requireNoMatch();
        }
        if (account.equals(guest)) {
            guest = null;
        } else if (account.equals(host)) {
            host = guest; // ADR-004 §6: the guest becomes the host
            guest = null;
        } else {
            return;
        }
        afterSeatChange(now);
    }

    public synchronized void removeGuest(UUID by, Instant now) {
        requireHost(by);
        requireNoMatch();
        if (guest != null) {
            removed.add(guest); // ADR-004 §6: a removed account cannot rejoin this room
            guest = null;
            afterSeatChange(now);
        }
    }

    public synchronized void configure(UUID by, RoomConfig newConfig, Instant now) {
        requireHost(by);
        requireNoMatch();
        config = newConfig;
        hostReady = guestReady = false; // ADR-004 §4: nobody starts a match they did not see
        lastActivity = now;
    }

    public synchronized void setReady(UUID account, boolean ready, Instant now) {
        if (!isMember(account)) {
            throw new RoomException(Reason.NOT_MEMBER);
        }
        requireNoMatch();
        if (guest == null) {
            throw new RoomException(Reason.NOT_FULL);
        }
        if (account.equals(host)) {
            hostReady = ready;
        } else {
            guestReady = ready;
        }
        lastActivity = now;
    }

    /** Starts the match once both players are ready. Returns true for exactly one caller. */
    public synchronized boolean startMatch(Instant now) {
        if ((state != State.FULL && state != State.AFTER_MATCH) || !bothReady()) {
            return false;
        }
        state = State.IN_MATCH;
        hostReady = guestReady = false; // a rematch needs both players to press ready again (ADR-004 §8)
        lastActivity = now;
        return true;
    }

    public synchronized void finishMatch(Instant now) {
        if (state == State.IN_MATCH) {
            state = State.AFTER_MATCH;
            lastActivity = now;
        }
    }

    synchronized boolean closeIfExpired(Instant now) {
        Duration idle = switch (state) {
            case OPEN -> Duration.ofMinutes(15);
            case FULL -> Duration.ofMinutes(30);
            case AFTER_MATCH -> Duration.ofMinutes(10);
            case IN_MATCH, CLOSED -> null; // a match always ends by itself (ADR-003)
        };
        if (idle != null && lastActivity.plus(idle).isBefore(now)) {
            state = State.CLOSED;
        }
        return state == State.CLOSED;
    }

    public synchronized boolean isMember(UUID account) {
        return state != State.CLOSED && (account.equals(host) || account.equals(guest));
    }

    public synchronized boolean isReady(UUID account) {
        return account.equals(host) ? hostReady : account.equals(guest) && guestReady;
    }

    public synchronized boolean bothReady() {
        return guest != null && hostReady && guestReady;
    }

    public String code() {
        return code;
    }

    public synchronized UUID host() {
        return host;
    }

    public synchronized UUID guest() {
        return guest;
    }

    public synchronized RoomConfig config() {
        return config;
    }

    public synchronized State state() {
        return state;
    }

    private void requireHost(UUID by) {
        if (!by.equals(host) || state == State.CLOSED) {
            throw new RoomException(Reason.NOT_HOST);
        }
    }

    synchronized boolean inMatch() {
        return state == State.IN_MATCH;
    }

    private void requireNoMatch() {
        if (state == State.IN_MATCH) {
            throw new RoomException(Reason.IN_MATCH);
        }
    }

    private void afterSeatChange(Instant now) {
        hostReady = guestReady = false;
        state = host == null ? State.CLOSED : State.OPEN;
        lastActivity = now;
    }
}
