package com.vocabarena.battle.web;

import com.vocabarena.battle.domain.BattleConfig;
import com.vocabarena.battle.domain.BattleEvent;
import com.vocabarena.battle.domain.Match;
import com.vocabarena.battle.domain.MatchStatus;
import com.vocabarena.battle.domain.PlayerSnapshot;
import com.vocabarena.battle.domain.PlayerStatus;
import com.vocabarena.battle.domain.RejectReason;
import com.vocabarena.battle.jdbc.MatchRepository;
import com.vocabarena.question.QuestionGenerator;
import com.vocabarena.question.QuizOption;
import com.vocabarena.question.QuizQuestion;
import com.vocabarena.room.RoomConfig;
import com.vocabarena.vocabulary.jdbc.VocabularyRepository;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Runs the 1v1 matches of private rooms: creates them from the room config, drives the server clock and stores the
 * result. Rules live in {@link Match} (Battle GDD v1.0); a disconnected player simply times out (ADR-003).
 * shortcut: running matches live in memory on one instance; a restart loses them (rooms too, ADR-004 §9).
 */
@Service
public class BattleService {

    /** Both screens load the battle before the first 12 s timer starts (ADR-004 §5). Presentation only. */
    static final Duration COUNTDOWN = Duration.ofSeconds(3);

    private static final Logger log = LoggerFactory.getLogger(BattleService.class);

    /** Published once per match, after the result is stored (or failed to store). */
    public record MatchFinished(UUID matchId, UUID host, UUID guest) {
    }

    public record QuestionView(int number, String prompt, List<QuizOption> options, Instant deadline) {
    }

    /** What one player may see of a running match: never the answer key, never account ids. */
    public record BattleSnapshot(UUID matchId, MatchStatus status, Instant startsAt, PlayerStatus yourStatus,
                                 int yourCorrect, int yourStreak, Instant stunEndsAt, QuestionView question,
                                 PlayerStatus opponentStatus, int opponentCorrect) {
    }

    private static final class ActiveMatch {
        final UUID id = UUID.randomUUID();
        final RoomConfig config;
        final List<QuizQuestion> questions;
        final Match match;
        final UUID host;
        final UUID guest;
        final Instant startsAt;
        final Map<String, Instant> deadlines = new ConcurrentHashMap<>();
        final Map<String, Instant> stunEnds = new ConcurrentHashMap<>();
        volatile Instant startedAt;

        ActiveMatch(RoomConfig config, List<QuizQuestion> questions, UUID host, UUID guest, Instant startsAt) {
            this.config = config;
            this.questions = questions;
            this.match = new Match(BattleConfig.DEFAULT,
                    questions.stream().map(QuizQuestion::toBattleQuestion).toList(), host.toString(),
                    guest.toString());
            this.host = host;
            this.guest = guest;
            this.startsAt = startsAt;
        }

        UUID opponentOf(UUID account) {
            return account.equals(host) ? guest : host;
        }
    }

    private final Map<UUID, ActiveMatch> byAccount = new ConcurrentHashMap<>();
    private final VocabularyRepository vocabulary;
    private final MatchRepository matches;
    private final ApplicationEventPublisher events;
    private final SecureRandom random = new SecureRandom(); // correct-option position must not be predictable

    public BattleService(VocabularyRepository vocabulary, MatchRepository matches,
                         ApplicationEventPublisher events) {
        this.vocabulary = vocabulary;
        this.matches = matches;
        this.events = events;
    }

    /** A fresh 15-question set for this config; throws if the group cannot fill a battle. */
    public List<QuizQuestion> questionsFor(RoomConfig config) {
        BattleConfig rules = BattleConfig.DEFAULT;
        List<QuizQuestion> questions = QuestionGenerator.generate(
                vocabulary.findPublished(config.topic(), config.level()), config.direction(),
                rules.questionCount(), rules.optionsPerQuestion(), random);
        if (questions.size() != rules.questionCount()) {
            throw new IllegalArgumentException("not enough words for a battle in " + config);
        }
        return questions;
    }

    /** Called by the room once both players are ready. The battle begins after {@link #COUNTDOWN}. */
    public UUID start(UUID host, UUID guest, RoomConfig config, List<QuizQuestion> questions, Instant now) {
        ActiveMatch active = new ActiveMatch(config, questions, host, guest, now.plus(COUNTDOWN));
        byAccount.put(host, active);
        byAccount.put(guest, active);
        return active.id;
    }

    /** Answers from the player's client. Rejections come back as {@link BattleEvent.AnswerRejected}. */
    public List<BattleEvent> submit(UUID account, String requestId, int questionNumber, String optionId) {
        ActiveMatch active = byAccount.get(account);
        if (active == null) {
            return List.of(new BattleEvent.AnswerRejected(account.toString(), questionNumber, requestId,
                    RejectReason.MATCH_NOT_IN_PROGRESS));
        }
        List<BattleEvent> result = active.match.submitAnswer(requestId, account.toString(), questionNumber,
                optionId, Instant.now());
        handle(active, result);
        return result;
    }

    public Optional<BattleSnapshot> snapshot(UUID account) {
        ActiveMatch active = byAccount.get(account);
        if (active == null) {
            return Optional.empty();
        }
        PlayerSnapshot you = active.match.player(account.toString());
        PlayerSnapshot opponent = active.match.player(active.opponentOf(account).toString());
        QuestionView question = null;
        if (active.match.status() == MatchStatus.IN_PROGRESS && you.status() == PlayerStatus.ANSWERING) {
            QuizQuestion q = active.questions.get(you.currentQuestion() - 1);
            question = new QuestionView(you.currentQuestion(), q.prompt(), q.options(),
                    active.deadlines.get(you.playerId()));
        }
        return Optional.of(new BattleSnapshot(active.id, active.match.status(), active.startsAt, you.status(),
                you.correctCount(), you.correctStreak(),
                you.status() == PlayerStatus.STUNNED ? active.stunEnds.get(you.playerId()) : null, question,
                opponent.status(), opponent.correctCount()));
    }

    /** The server clock: starts matches after the countdown and applies timeouts and stun endings. */
    @Scheduled(fixedDelay = 200)
    public void tick() {
        Instant now = Instant.now();
        for (ActiveMatch active : Set.copyOf(byAccount.values())) {
            if (active.match.status() == MatchStatus.CREATED) {
                if (!now.isBefore(active.startsAt)) {
                    handle(active, active.match.start(now)); // only this scheduler thread starts matches
                }
            } else {
                handle(active, active.match.advanceTime(now));
            }
        }
    }

    private void handle(ActiveMatch active, List<BattleEvent> battleEvents) {
        for (BattleEvent event : battleEvents) {
            switch (event) {
                case BattleEvent.BattleStarted e -> active.startedAt = e.at();
                case BattleEvent.QuestionOpened e -> active.deadlines.put(e.playerId(), e.deadline());
                case BattleEvent.StunStarted e -> active.stunEnds.put(e.playerId(), e.endsAt());
                case BattleEvent.MatchResolved e -> finish(active, e);
                default -> {
                }
            }
        }
    }

    private void finish(ActiveMatch active, BattleEvent.MatchResolved resolved) {
        byAccount.remove(active.host, active);
        byAccount.remove(active.guest, active);
        try {
            matches.save(active.id, active.config, active.startedAt, resolved.at(), resolved.result(),
                    active.questions, List.of(active.match.player(active.host.toString()),
                            active.match.player(active.guest.toString())));
        } catch (RuntimeException e) {
            // The players still get their result screen; only history and review lose this match.
            log.error("could not store match {}", active.id, e);
        }
        events.publishEvent(new MatchFinished(active.id, active.host, active.guest));
    }
}
