package com.vocabarena.battle.web;

import com.vocabarena.battle.domain.AnswerOutcome;
import com.vocabarena.battle.domain.BattleConfig;
import com.vocabarena.battle.domain.BattleEvent;
import com.vocabarena.battle.domain.CharacterSelection;
import com.vocabarena.battle.domain.Match;
import com.vocabarena.battle.domain.MatchResult;
import com.vocabarena.battle.domain.MatchStatus;
import com.vocabarena.battle.domain.PlayerSnapshot;
import com.vocabarena.battle.domain.PlayerStatus;
import com.vocabarena.battle.domain.Question;
import com.vocabarena.battle.domain.RejectReason;
import com.vocabarena.battle.jdbc.MatchRepository;
import com.vocabarena.character.GameCharacter;
import com.vocabarena.character.jdbc.CharacterRepository;
import com.vocabarena.question.QuestionGenerator;
import com.vocabarena.question.QuizOption;
import com.vocabarena.question.QuizQuestion;
import com.vocabarena.room.RoomConfig;
import com.vocabarena.vocabulary.jdbc.VocabularyRepository;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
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

    /** One wire message for one account (ADR-011); the realtime gateway only delivers it. */
    public record Outgoing(UUID to, String eventType, UUID matchId, Object payload) {
    }

    public record BattleMessages(List<Outgoing> messages) {
    }

    // Wire payloads (docs/api/BATTLE_API.md). "side" is YOU or OPPONENT from the receiver's view: no account ids.
    public record QuestionView(int number, String prompt, List<QuizOption> options, Instant deadline) {
    }

    public record Started(Instant startedAt) {
    }

    public record AnswerResult(int questionNumber, AnswerOutcome outcome, String selectedOptionId,
                               String correctOptionId) {
    }

    public record Rejected(int questionNumber, String requestId, RejectReason reason) {
    }

    public record Progress(String side, int questionNumber, int correctCount) {
    }

    /** Character GDD v1.0 §10.3: only whitelisted keys from the catalog, never file paths. */
    public record Attack(String side, int questionNumber, String characterId, String skillId, String animationKey,
                         String vfxKey, String sfxKey) {
    }

    public record Stun(String side, Instant endsAt, String characterId) {
    }

    public record Completed(String side, long completionTimeMs) {
    }

    public record PlayerStats(int correct, int wrong, int timeout, int longestStreak, long completionTimeMs) {
    }

    /** A question the player got wrong or missed, for the result screen and review (SAD journey C). */
    public record ReviewItem(int questionNumber, String prompt, String correctText, String yourText,
                             AnswerOutcome outcome) {
    }

    public record ResultView(String outcome, PlayerStats you, PlayerStats opponent, List<ReviewItem> review) {
    }

    /** What one player may see of a running match: never the answer key, never account ids. */
    public record BattleSnapshot(UUID matchId, MatchStatus status, Instant selectUntil, Instant startsAt,
                                 String yourCharacter, boolean yourLocked, PlayerStatus yourStatus, int yourCorrect,
                                 int yourStreak, Instant stunEndsAt, QuestionView question,
                                 String opponentCharacter, boolean opponentLocked, PlayerStatus opponentStatus,
                                 int opponentCorrect) {
    }

    private static final class ActiveMatch {
        final UUID id = UUID.randomUUID();
        final RoomConfig config;
        final List<QuizQuestion> questions; // original order, as stored (match_questions)
        final Map<String, List<QuizQuestion>> orders; // ADR-022: what each player sees, in their own order
        final Match match;
        final UUID host;
        final UUID guest;
        final Map<String, GameCharacter> roster;
        final CharacterSelection selection;
        volatile Instant startsAt; // null until both characters are locked in
        final Map<String, Instant> deadlines = new ConcurrentHashMap<>();
        final Map<String, Instant> stunEnds = new ConcurrentHashMap<>();
        volatile Instant startedAt;

        ActiveMatch(RoomConfig config, List<QuizQuestion> questions, UUID host, UUID guest,
                    List<GameCharacter> roster, Instant now, Random random) {
            this.config = config;
            this.questions = questions;
            this.orders = Map.of(host.toString(), QuestionGenerator.shuffledCopy(questions, random),
                    guest.toString(), QuestionGenerator.shuffledCopy(questions, random));
            this.match = new Match(BattleConfig.DEFAULT, battle(orders.get(host.toString())),
                    battle(orders.get(guest.toString())), host.toString(), guest.toString());
            this.host = host;
            this.guest = guest;
            this.roster = roster.stream().collect(Collectors.toMap(GameCharacter::code, c -> c));
            this.selection = new CharacterSelection(this.roster.keySet(), List.of(host.toString(), guest.toString()),
                    now.plus(CharacterSelection.TIME_LIMIT));
        }

        private static List<Question> battle(List<QuizQuestion> questions) {
            return questions.stream().map(QuizQuestion::toBattleQuestion).toList();
        }

        /** The question a player sees as their {@code number} (1-based). */
        QuizQuestion question(String playerId, int number) {
            return orders.get(playerId).get(number - 1);
        }

        GameCharacter characterOf(String playerId) {
            return roster.get(selection.character(playerId));
        }

        UUID opponentOf(UUID account) {
            return account.equals(host) ? guest : host;
        }
    }

    private final Map<UUID, ActiveMatch> byAccount = new ConcurrentHashMap<>();
    // shortcut: last result per account in memory so a reload in AFTER_MATCH shows it; read from the DB after a restart is not supported.
    private final Map<UUID, ResultView> lastResults = new ConcurrentHashMap<>();
    private final VocabularyRepository vocabulary;
    private final MatchRepository matches;
    private final CharacterRepository characters;
    private final ApplicationEventPublisher events;
    private final SecureRandom random = new SecureRandom(); // correct-option position must not be predictable

    public BattleService(VocabularyRepository vocabulary, MatchRepository matches, CharacterRepository characters,
                         ApplicationEventPublisher events) {
        this.vocabulary = vocabulary;
        this.characters = characters;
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

    /**
     * Called by the room once both players are ready: character select (Character GDD §7) opens first, and the
     * battle begins {@link #COUNTDOWN} after both are locked in.
     */
    public UUID start(UUID host, UUID guest, RoomConfig config, List<QuizQuestion> questions, Instant now) {
        ActiveMatch active = new ActiveMatch(config, questions, host, guest, characters.findPlayable(), now, random);
        byAccount.put(host, active);
        byAccount.put(guest, active);
        lastResults.remove(host);
        lastResults.remove(guest);
        publish(List.of(state(active, host), state(active, guest)));
        return active.id;
    }

    /** CHARACTER_PICK (highlight) or CHARACTER_LOCK (LOCK IN) from a player's client. */
    public void selectCharacter(UUID account, String characterId, boolean lock) {
        ActiveMatch active = byAccount.get(account);
        if (active == null) {
            publish(List.of(refused(account, null)));
            return;
        }
        synchronized (active) {
            Instant now = Instant.now();
            boolean accepted = lock ? active.selection.lock(account.toString(), characterId, now)
                    : active.selection.pick(account.toString(), characterId, now);
            if (!accepted) {
                publish(List.of(refused(account, active.id)));
                return;
            }
            if (active.selection.allLocked()) {
                active.startsAt = now.plus(COUNTDOWN);
            }
            publish(List.of(state(active, active.host), state(active, active.guest)));
        }
    }

    private static Outgoing refused(UUID account, UUID matchId) {
        return new Outgoing(account, "COMMAND_REJECTED", matchId, Map.of("reason", "CHARACTER_REFUSED"));
    }

    /** An answer from the player's client; results and rejections go out as wire messages. */
    public void submit(UUID account, String requestId, int questionNumber, String optionId) {
        ActiveMatch active = byAccount.get(account);
        if (active == null) {
            publish(List.of(new Outgoing(account, "ANSWER_REJECTED", null,
                    new Rejected(questionNumber, requestId, RejectReason.MATCH_NOT_IN_PROGRESS))));
            return;
        }
        synchronized (active) { // one match publishes its event batches in order
            handle(active, active.match.submitAnswer(requestId, account.toString(), questionNumber, optionId,
                    Instant.now()));
        }
    }

    /** Sent when a client (re)connects: the running match, or the last result while the room is AFTER_MATCH. */
    public List<Outgoing> onConnect(UUID account) {
        ActiveMatch active = byAccount.get(account);
        if (active != null) {
            return List.of(state(active, account));
        }
        ResultView result = lastResults.get(account);
        return result == null ? List.of() : List.of(new Outgoing(account, "BATTLE_RESULT", null, result));
    }

    public Optional<BattleSnapshot> snapshot(UUID account) {
        ActiveMatch active = byAccount.get(account);
        return active == null ? Optional.empty() : Optional.of(snapshot(active, account));
    }

    private Outgoing state(ActiveMatch active, UUID account) {
        return new Outgoing(account, "BATTLE_STATE", active.id, snapshot(active, account));
    }

    private BattleSnapshot snapshot(ActiveMatch active, UUID account) {
        PlayerSnapshot you = active.match.player(account.toString());
        PlayerSnapshot opponent = active.match.player(active.opponentOf(account).toString());
        QuestionView question = null;
        if (active.match.status() == MatchStatus.IN_PROGRESS && you.status() == PlayerStatus.ANSWERING) {
            QuizQuestion q = active.question(you.playerId(), you.currentQuestion());
            question = new QuestionView(you.currentQuestion(), q.prompt(), q.options(),
                    active.deadlines.get(you.playerId()));
        }
        CharacterSelection select = active.selection;
        return new BattleSnapshot(active.id, active.match.status(), select.deadline(), active.startsAt,
                select.character(you.playerId()), select.isLocked(you.playerId()), you.status(),
                you.correctCount(), you.correctStreak(),
                you.status() == PlayerStatus.STUNNED ? active.stunEnds.get(you.playerId()) : null, question,
                select.character(opponent.playerId()), select.isLocked(opponent.playerId()), opponent.status(),
                opponent.correctCount());
    }

    /** The server clock: starts matches after the countdown and applies timeouts and stun endings. */
    @Scheduled(fixedDelay = 200)
    public void tick() {
        Instant now = Instant.now();
        for (ActiveMatch active : Set.copyOf(byAccount.values())) {
            synchronized (active) {
                if (active.startsAt == null) {
                    if (active.selection.resolve(now, random)) { // 30 s are up: nobody waits forever
                        active.startsAt = now.plus(COUNTDOWN);
                        publish(List.of(state(active, active.host), state(active, active.guest)));
                    }
                } else if (active.match.status() == MatchStatus.CREATED) {
                    if (!now.isBefore(active.startsAt)) {
                        handle(active, active.match.start(now)); // only this scheduler thread starts matches
                    }
                } else {
                    handle(active, active.match.advanceTime(now));
                }
            }
        }
    }

    /** Updates the snapshot trackers and turns domain events into per-player wire messages (GDD Battle §8.3). */
    private void handle(ActiveMatch active, List<BattleEvent> battleEvents) {
        List<Outgoing> out = new ArrayList<>();
        BattleEvent.MatchResolved resolved = null;
        for (BattleEvent event : battleEvents) {
            switch (event) {
                case BattleEvent.BattleStarted e -> {
                    active.startedAt = e.at();
                    both(active, out, "BATTLE_STARTED", side -> new Started(e.at()));
                }
                case BattleEvent.QuestionOpened e -> {
                    active.deadlines.put(e.playerId(), e.deadline());
                    QuizQuestion q = active.question(e.playerId(), e.questionNumber());
                    out.add(new Outgoing(UUID.fromString(e.playerId()), "QUESTION_STARTED", active.id,
                            new QuestionView(e.questionNumber(), q.prompt(), q.options(), e.deadline())));
                }
                case BattleEvent.AnswerRecorded e -> {
                    UUID player = UUID.fromString(e.playerId());
                    out.add(new Outgoing(player, "ANSWER_RESULT", active.id, new AnswerResult(e.questionNumber(),
                            e.outcome(), e.selectedOptionId(), e.correctOptionId())));
                    out.add(new Outgoing(active.opponentOf(player), "PLAYER_PROGRESS_UPDATED", active.id,
                            new Progress("OPPONENT", e.questionNumber(),
                                    active.match.player(e.playerId()).correctCount())));
                }
                case BattleEvent.AnswerRejected e -> out.add(new Outgoing(UUID.fromString(e.playerId()),
                        "ANSWER_REJECTED", active.id, new Rejected(e.questionNumber(), e.requestId(), e.reason())));
                case BattleEvent.BasicAttack e -> both(active, out, "BASIC_ATTACK_EVENT", e.playerId(),
                        side -> attack(active, side, e.playerId(), e.questionNumber(), "BASIC"));
                case BattleEvent.UltimateAttack e -> both(active, out, "ULTIMATE_ATTACK_EVENT", e.playerId(),
                        side -> attack(active, side, e.playerId(), e.questionNumber(), "ULTIMATE"));
                case BattleEvent.StunStarted e -> {
                    active.stunEnds.put(e.playerId(), e.endsAt());
                    both(active, out, "PLAYER_STUN_STARTED", e.playerId(),
                            side -> new Stun(side, e.endsAt(), active.selection.character(e.playerId())));
                }
                case BattleEvent.StunEnded e -> both(active, out, "PLAYER_STUN_ENDED", e.playerId(),
                        side -> new Stun(side, e.at(), active.selection.character(e.playerId())));
                case BattleEvent.PlayerCompleted e -> both(active, out, "PLAYER_COMPLETED", e.playerId(),
                        side -> new Completed(side, e.completionTime().toMillis()));
                case BattleEvent.MatchResolved e -> resolved = e;
            }
        }
        if (resolved != null) {
            for (UUID player : List.of(active.host, active.guest)) {
                ResultView result = result(active, player, resolved.result());
                lastResults.put(player, result);
                out.add(new Outgoing(player, "BATTLE_RESULT", active.id, result));
            }
        }
        publish(out);
        if (resolved != null) {
            finish(active, resolved);
        }
    }

    /** The same event to both players; {@code side} says whether the receiver or the opponent did it. */
    private static void both(ActiveMatch active, List<Outgoing> out, String type, String actor,
                             Function<String, Object> payload) {
        for (UUID to : List.of(active.host, active.guest)) {
            out.add(new Outgoing(to, type, active.id, payload.apply(to.toString().equals(actor) ? "YOU" : "OPPONENT")));
        }
    }

    private static void both(ActiveMatch active, List<Outgoing> out, String type, Function<String, Object> payload) {
        both(active, out, type, null, payload);
    }

    private static Attack attack(ActiveMatch active, String side, String playerId, int questionNumber, String type) {
        GameCharacter character = active.characterOf(playerId);
        GameCharacter.Skill skill = character.skill(type);
        return new Attack(side, questionNumber, character.code(), skill.code(), skill.animationKey(), skill.vfxKey(),
                skill.sfxKey());
    }

    private ResultView result(ActiveMatch active, UUID player, MatchResult result) {
        PlayerSnapshot you = active.match.player(player.toString());
        PlayerSnapshot opponent = active.match.player(active.opponentOf(player).toString());
        String outcome = result.outcome() == MatchResult.Outcome.DRAW ? "DRAW"
                : player.toString().equals(result.winnerId()) ? "WIN" : "LOSE";
        List<ReviewItem> review = you.answers().stream().filter(a -> a.outcome() != AnswerOutcome.CORRECT)
                .map(a -> {
                    QuizQuestion q = active.question(player.toString(), a.questionNumber());
                    return new ReviewItem(a.questionNumber(), q.prompt(), text(q, a.correctOptionId()),
                            a.selectedOptionId() == null ? null : text(q, a.selectedOptionId()), a.outcome());
                }).toList();
        return new ResultView(outcome, stats(you), stats(opponent), review);
    }

    private static PlayerStats stats(PlayerSnapshot p) {
        return new PlayerStats(p.correctCount(), p.wrongCount(), p.timeoutCount(), p.longestCorrectStreak(),
                p.completionTime().toMillis());
    }

    private static String text(QuizQuestion q, String optionId) {
        return q.options().stream().filter(o -> o.id().equals(optionId)).map(QuizOption::text).findFirst()
                .orElseThrow();
    }

    private void publish(List<Outgoing> messages) {
        if (!messages.isEmpty()) {
            events.publishEvent(new BattleMessages(messages));
        }
    }

    private void finish(ActiveMatch active, BattleEvent.MatchResolved resolved) {
        byAccount.remove(active.host, active);
        byAccount.remove(active.guest, active);
        try {
            matches.save(active.id, active.config, active.startedAt, resolved.at(), resolved.result(),
                    active.questions, List.of(active.match.player(active.host.toString()),
                            active.match.player(active.guest.toString())),
                    Map.of(active.host.toString(), active.selection.character(active.host.toString()),
                            active.guest.toString(), active.selection.character(active.guest.toString())));
        } catch (RuntimeException e) {
            // The players still get their result screen; only history and review lose this match.
            log.error("could not store match {}", active.id, e);
        }
        events.publishEvent(new MatchFinished(active.id, active.host, active.guest));
    }
}
