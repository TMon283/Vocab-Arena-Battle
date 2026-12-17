package com.vocabarena.battle.jdbc;

import com.vocabarena.battle.domain.BattleEvent;
import com.vocabarena.battle.domain.MatchResult;
import com.vocabarena.battle.domain.PlayerSnapshot;
import com.vocabarena.question.QuizOption;
import com.vocabarena.question.QuizQuestion;
import com.vocabarena.room.RoomConfig;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Finished matches (V3__matches.sql). Player ids in the domain are account ids as strings. */
@Repository
public class MatchRepository {

    private final JdbcClient jdbc;

    public MatchRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void save(UUID matchId, RoomConfig config, Instant startedAt, Instant finishedAt, MatchResult result,
                     List<QuizQuestion> questions, List<PlayerSnapshot> players, Map<String, String> characters) {
        jdbc.sql("""
                        INSERT INTO matches (id, topic, cefr_level, direction, started_at, finished_at, outcome, winner_id)
                        VALUES (:id, :topic, :level, :direction, :started, :finished, :outcome, :winner)
                        """)
                .param("id", matchId).param("topic", config.topic()).param("level", config.level().name())
                .param("direction", config.direction().name()).param("started", utc(startedAt))
                .param("finished", utc(finishedAt)).param("outcome", result.outcome().name())
                .param("winner", result.winnerId() == null ? null : UUID.fromString(result.winnerId()), Types.OTHER)
                .update();
        for (int i = 0; i < questions.size(); i++) {
            QuizQuestion q = questions.get(i);
            jdbc.sql("""
                            INSERT INTO match_questions (match_id, question_number, vocabulary_item_id, prompt, correct_text)
                            VALUES (:match, :number, :item, :prompt, :correct)
                            """)
                    .param("match", matchId).param("number", i + 1).param("item", q.vocabularyItemId())
                    .param("prompt", q.prompt()).param("correct", text(q, q.correctOptionId()))
                    .update();
        }
        for (PlayerSnapshot p : players) {
            UUID account = UUID.fromString(p.playerId());
            jdbc.sql("""
                            INSERT INTO match_players (match_id, account_id, correct_count, wrong_count, timeout_count,
                                                       longest_streak, completion_time_ms, character_code)
                            VALUES (:match, :account, :correct, :wrong, :timeout, :streak, :completion, :character)
                            """)
                    .param("match", matchId).param("account", account).param("correct", p.correctCount())
                    .param("wrong", p.wrongCount()).param("timeout", p.timeoutCount())
                    .param("streak", p.longestCorrectStreak()).param("completion", p.completionTime().toMillis())
                    .param("character", characters.get(p.playerId()))
                    .update();
            for (BattleEvent.AnswerRecorded a : p.answers()) {
                // ADR-022: players answer in their own order; store against the original question number
                int number = numberOf(questions, a.questionId());
                jdbc.sql("""
                                INSERT INTO match_answers (match_id, account_id, question_number, outcome, selected_text,
                                                           answer_time_ms)
                                VALUES (:match, :account, :number, :outcome, :selected, :ms)
                                """)
                        .param("match", matchId).param("account", account).param("number", number)
                        .param("outcome", a.outcome().name())
                        .param("selected", a.selectedOptionId() == null ? null
                                : text(questions.get(number - 1), a.selectedOptionId()), Types.VARCHAR)
                        .param("ms", a.answerTime().toMillis())
                        .update();
            }
        }
    }

    private static int numberOf(List<QuizQuestion> questions, String questionId) {
        for (int i = 0; i < questions.size(); i++) {
            if (questions.get(i).id().equals(questionId)) {
                return i + 1;
            }
        }
        throw new IllegalArgumentException("answer to unknown question " + questionId);
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }

    private static String text(QuizQuestion q, String optionId) {
        return q.options().stream().filter(o -> o.id().equals(optionId)).map(QuizOption::text).findFirst()
                .orElseThrow();
    }
}
