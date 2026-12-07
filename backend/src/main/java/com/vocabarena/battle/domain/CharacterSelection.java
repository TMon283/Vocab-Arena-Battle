package com.vocabarena.battle.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Character select before a match (Character GDD v1.0 §7). Characters are cosmetic: any playable one, mirror matches
 * allowed, final after LOCK IN. Owner decision 2026-12-07: after {@link #TIME_LIMIT} everyone left is locked in.
 */
public final class CharacterSelection {

    public static final Duration TIME_LIMIT = Duration.ofSeconds(30);

    private final Set<String> roster;
    private final List<String> players;
    private final Instant deadline;
    private final Map<String, String> picked = new HashMap<>();
    private final Set<String> locked = new HashSet<>();

    public CharacterSelection(Set<String> roster, List<String> players, Instant deadline) {
        this.roster = Set.copyOf(roster);
        this.players = List.copyOf(players);
        this.deadline = deadline;
    }

    /** Highlights a character; returns false if refused (unknown id, not a player, already locked, too late). */
    public synchronized boolean pick(String player, String characterId, Instant now) {
        if (characterId == null || !open(player, now) || !roster.contains(characterId)) {
            return false;
        }
        picked.put(player, characterId);
        return true;
    }

    public synchronized boolean lock(String player, String characterId, Instant now) {
        if (!pick(player, characterId, now)) {
            return false;
        }
        locked.add(player);
        return true;
    }

    /** Locks everyone left once the time is up: their highlighted character, or a random one. */
    public synchronized boolean resolve(Instant now, Random random) {
        if (!now.isBefore(deadline)) {
            List<String> choices = new ArrayList<>(roster);
            choices.sort(null); // stable order, so a seeded Random gives the same pick
            for (String p : players) {
                picked.putIfAbsent(p, choices.get(random.nextInt(choices.size())));
                locked.add(p);
            }
        }
        return allLocked();
    }

    public synchronized boolean allLocked() {
        return locked.containsAll(players);
    }

    public synchronized boolean isLocked(String player) {
        return locked.contains(player);
    }

    /** The highlighted or locked character, or null. */
    public synchronized String character(String player) {
        return picked.get(player);
    }

    public Instant deadline() {
        return deadline;
    }

    private boolean open(String player, Instant now) {
        return players.contains(player) && !locked.contains(player) && now.isBefore(deadline);
    }
}
