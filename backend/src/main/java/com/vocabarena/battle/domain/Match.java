package com.vocabarena.battle.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Server-authoritative 1v1 battle (Battle GDD v1.0). Pure domain: no Spring, database or WebSocket.
 * Time is passed in by the caller; every state change happens inside one synchronized method, so an answer and a
 * timeout for the same question can never both be recorded.
 */
public final class Match {

    private final BattleConfig config;
    private final Map<String, PlayerState> players = new LinkedHashMap<>();
    private MatchStatus status = MatchStatus.CREATED;
    private Instant startedAt;
    private Instant latestNow;
    private MatchResult result;

    public Match(BattleConfig config, List<Question> questions, String playerA, String playerB) {
        this(config, questions, questions, playerA, playerB);
    }

    /** ADR-022: each player answers the same questions in their own order (and their own option order). */
    public Match(BattleConfig config, List<Question> questionsA, List<Question> questionsB, String playerA,
                 String playerB) {
        validate(config, questionsA);
        validate(config, questionsB);
        if (!new HashSet<>(questionsA.stream().map(Question::id).toList())
                .equals(new HashSet<>(questionsB.stream().map(Question::id).toList()))) {
            throw new IllegalArgumentException("both players must get the same question set");
        }
        if (playerA.equals(playerB)) {
            throw new IllegalArgumentException("a match needs two different players");
        }
        this.config = config;
        players.put(playerA, new PlayerState(playerA, questionsA));
        players.put(playerB, new PlayerState(playerB, questionsB));
    }

    private static void validate(BattleConfig config, List<Question> questions) {
        if (questions.size() != config.questionCount()) {
            throw new IllegalArgumentException("expected " + config.questionCount() + " questions");
        }
        for (Question q : questions) {
            if (q.optionIds().size() != config.optionsPerQuestion()) {
                throw new IllegalArgumentException(q.id() + " must have " + config.optionsPerQuestion() + " options");
            }
        }
    }

    public synchronized List<BattleEvent> start(Instant now) {
        if (status != MatchStatus.CREATED) {
            throw new IllegalStateException("match already started");
        }
        status = MatchStatus.IN_PROGRESS;
        now = monotonic(now);
        startedAt = now;
        List<BattleEvent> events = new ArrayList<>();
        events.add(new BattleEvent.BattleStarted(now));
        for (PlayerState p : players.values()) {
            open(p, 1, now, events);
        }
        return events;
    }

    /** Applies timeouts and stun endings that are due at {@code now}. Call it from a scheduler or before reads. */
    public synchronized List<BattleEvent> advanceTime(Instant now) {
        List<BattleEvent> events = new ArrayList<>();
        advance(monotonic(now), events);
        return events;
    }

    public synchronized List<BattleEvent> submitAnswer(String requestId, String playerId, int questionNumber,
                                                       String optionId, Instant now) {
        now = monotonic(now);
        List<BattleEvent> events = new ArrayList<>();
        PlayerState p = players.get(playerId);
        if (p != null && p.processedRequests.contains(requestId)) {
            return events; // duplicate delivery of an accepted answer: idempotent no-op
        }
        if (status != MatchStatus.IN_PROGRESS) {
            return reject(events, playerId, questionNumber, requestId, RejectReason.MATCH_NOT_IN_PROGRESS);
        }
        if (p == null) {
            return reject(events, playerId, questionNumber, requestId, RejectReason.UNKNOWN_PLAYER);
        }
        boolean late = p.status == PlayerStatus.ANSWERING && questionNumber == p.questionNumber
                && now.isAfter(p.deadline);
        advance(now, events);
        if (late) {
            return reject(events, playerId, questionNumber, requestId, RejectReason.ANSWER_TOO_LATE);
        }
        if (p.status == PlayerStatus.WAITING_FOR_OPPONENT) {
            return reject(events, playerId, questionNumber, requestId, RejectReason.PLAYER_COMPLETED);
        }
        if (p.status == PlayerStatus.STUNNED) {
            return reject(events, playerId, questionNumber, requestId, RejectReason.PLAYER_STUNNED);
        }
        if (questionNumber != p.questionNumber) {
            return reject(events, playerId, questionNumber, requestId, RejectReason.NOT_CURRENT_QUESTION);
        }
        Question q = p.questions.get(p.questionNumber - 1);
        if (!q.optionIds().contains(optionId)) {
            return reject(events, playerId, questionNumber, requestId, RejectReason.UNKNOWN_OPTION);
        }
        p.processedRequests.add(requestId);
        if (q.correctOptionId().equals(optionId)) {
            record(p, q, AnswerOutcome.CORRECT, optionId, now, events);
            p.correctCount++;
            p.correctStreak++;
            p.currentRun++;
            p.longestRun = Math.max(p.longestRun, p.currentRun);
            if (p.correctStreak == config.ultimateStreak()) {
                p.correctStreak = 0;
                p.ultimateCount++;
                events.add(new BattleEvent.UltimateAttack(p.id, p.questionNumber));
            } else {
                p.basicCount++;
                events.add(new BattleEvent.BasicAttack(p.id, p.questionNumber));
            }
            if (isLastQuestion(p)) {
                complete(p, now, events);
            } else {
                open(p, p.questionNumber + 1, now, events);
            }
        } else {
            record(p, q, AnswerOutcome.WRONG, optionId, now, events);
            p.wrongCount++;
            penalize(p, now, events);
        }
        return events;
    }

    public synchronized PlayerSnapshot player(String playerId) {
        PlayerState p = players.get(playerId);
        if (p == null) {
            throw new IllegalArgumentException("not a player in this match: " + playerId);
        }
        return new PlayerSnapshot(p.id, p.status, p.questionNumber, p.correctCount, p.wrongCount, p.timeoutCount,
                p.correctStreak, p.longestRun, p.basicCount, p.ultimateCount, p.completionTime, List.copyOf(p.answers));
    }

    public synchronized Optional<MatchResult> result() {
        return Optional.ofNullable(result);
    }

    public synchronized MatchStatus status() {
        return status;
    }

    /** Callers may stamp requests before taking the lock; never let server time move backwards. */
    private Instant monotonic(Instant now) {
        if (latestNow == null || now.isAfter(latestNow)) {
            latestNow = now;
        }
        return latestNow;
    }

    private static List<BattleEvent> reject(List<BattleEvent> events, String playerId, int questionNumber,
                                            String requestId, RejectReason reason) {
        events.add(new BattleEvent.AnswerRejected(playerId, questionNumber, requestId, reason));
        return events;
    }

    private void advance(Instant now, List<BattleEvent> events) {
        if (status != MatchStatus.IN_PROGRESS) {
            return;
        }
        for (PlayerState p : players.values()) {
            boolean changed = true;
            while (changed) {
                changed = false;
                if (p.status == PlayerStatus.ANSWERING && now.isAfter(p.deadline)) {
                    Question q = p.questions.get(p.questionNumber - 1);
                    record(p, q, AnswerOutcome.TIMEOUT, null, p.deadline, events);
                    p.timeoutCount++;
                    penalize(p, p.deadline, events);
                    changed = true;
                } else if (p.status == PlayerStatus.STUNNED && !now.isBefore(p.stunEndsAt)) {
                    events.add(new BattleEvent.StunEnded(p.id, p.stunEndsAt));
                    open(p, p.questionNumber + 1, p.stunEndsAt, events);
                    changed = true;
                }
            }
        }
    }

    /** Wrong answer or timeout: streak resets and the player is locked out for the stun duration. */
    private void penalize(PlayerState p, Instant at, List<BattleEvent> events) {
        p.correctStreak = 0;
        p.currentRun = 0;
        p.stunEndsAt = at.plus(config.stunDuration());
        events.add(new BattleEvent.StunStarted(p.id, p.questionNumber, at, p.stunEndsAt));
        if (isLastQuestion(p)) {
            complete(p, at, events); // ADR-012: the stun animation may play, but adds nothing to completion time
        } else {
            p.status = PlayerStatus.STUNNED;
        }
    }

    private boolean isLastQuestion(PlayerState p) {
        return p.questionNumber == p.questions.size();
    }

    private void complete(PlayerState p, Instant at, List<BattleEvent> events) {
        p.status = PlayerStatus.WAITING_FOR_OPPONENT;
        p.completionTime = Duration.between(startedAt, at);
        events.add(new BattleEvent.PlayerCompleted(p.id, at, p.completionTime));
        if (players.values().stream().allMatch(x -> x.status == PlayerStatus.WAITING_FOR_OPPONENT)) {
            players.values().forEach(x -> x.status = PlayerStatus.MATCH_FINISHED);
            status = MatchStatus.COMPLETED;
            List<PlayerState> both = List.copyOf(players.values());
            result = resolve(both.get(0), both.get(1));
            events.add(new BattleEvent.MatchResolved(result, at));
        }
    }

    /** Battle GDD v1.0 §6.3: more correct answers wins; then lower completion time; otherwise a draw. */
    private static MatchResult resolve(PlayerState a, PlayerState b) {
        int byCorrect = Integer.compare(a.correctCount, b.correctCount);
        if (byCorrect != 0) {
            return byCorrect > 0 ? MatchResult.win(a.id, b.id) : MatchResult.win(b.id, a.id);
        }
        int byTime = a.completionTime.compareTo(b.completionTime);
        if (byTime != 0) {
            return byTime < 0 ? MatchResult.win(a.id, b.id) : MatchResult.win(b.id, a.id);
        }
        return MatchResult.draw();
    }

    private void record(PlayerState p, Question q, AnswerOutcome outcome, String selected, Instant at,
                        List<BattleEvent> events) {
        BattleEvent.AnswerRecorded answer = new BattleEvent.AnswerRecorded(p.id, p.questionNumber, q.id(), outcome,
                selected, q.correctOptionId(), at, Duration.between(p.openedAt, at));
        p.answers.add(answer);
        events.add(answer);
    }

    private void open(PlayerState p, int number, Instant openedAt, List<BattleEvent> events) {
        p.status = PlayerStatus.ANSWERING;
        p.questionNumber = number;
        p.openedAt = openedAt;
        p.deadline = openedAt.plus(config.answerTime());
        events.add(new BattleEvent.QuestionOpened(p.id, number, p.questions.get(number - 1).id(), openedAt,
                p.deadline));
    }

    private static final class PlayerState {
        final String id;
        final List<Question> questions;
        final List<BattleEvent.AnswerRecorded> answers = new ArrayList<>();
        final Set<String> processedRequests = new HashSet<>();
        PlayerStatus status = PlayerStatus.ANSWERING;
        int questionNumber;
        Instant openedAt;
        Instant deadline;
        Instant stunEndsAt;
        Duration completionTime;
        int correctCount;
        int wrongCount;
        int timeoutCount;
        int correctStreak;
        int currentRun;
        int longestRun;
        int basicCount;
        int ultimateCount;

        PlayerState(String id, List<Question> questions) {
            this.id = id;
            this.questions = List.copyOf(questions);
        }
    }
}
