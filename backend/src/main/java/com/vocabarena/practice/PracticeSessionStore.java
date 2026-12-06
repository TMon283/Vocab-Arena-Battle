package com.vocabarena.practice;

import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * In-memory practice sessions with expiry and a hard size cap, so memory cannot grow without bound.
 * shortcut: one backend instance, sessions lost on restart; move to PostgreSQL/Redis when practice history is stored
 * per player (needs accounts, M4) or when running more than one instance.
 */
public final class PracticeSessionStore {

    private final Duration ttl;
    private final int capacity;
    private final LinkedHashMap<String, PracticeSession> sessions = new LinkedHashMap<>(); // oldest first

    public PracticeSessionStore(Duration ttl, int capacity) {
        this.ttl = ttl;
        this.capacity = capacity;
    }

    public synchronized void add(PracticeSession session, Instant now) {
        removeExpired(now);
        Iterator<String> oldest = sessions.keySet().iterator();
        while (sessions.size() >= capacity && oldest.hasNext()) {
            oldest.next();
            oldest.remove();
        }
        sessions.put(session.id(), session);
    }

    public synchronized PracticeSession get(String id, Instant now) {
        removeExpired(now);
        PracticeSession session = sessions.get(id);
        if (session == null) {
            throw new NoSuchElementException("practice session not found or expired");
        }
        return session;
    }

    public synchronized int size() {
        return sessions.size();
    }

    private void removeExpired(Instant now) {
        sessions.entrySet().removeIf((Map.Entry<String, PracticeSession> e) ->
                e.getValue().createdAt().plus(ttl).isBefore(now));
    }
}
