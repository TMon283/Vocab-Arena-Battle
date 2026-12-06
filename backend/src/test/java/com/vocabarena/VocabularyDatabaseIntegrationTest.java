package com.vocabarena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vocabarena.battle.domain.BattleConfig;
import com.vocabarena.battle.domain.Match;
import com.vocabarena.question.QuestionGenerator;
import com.vocabarena.question.QuizQuestion;
import com.vocabarena.question.TranslationDirection;
import com.vocabarena.vocabulary.CefrLevel;
import com.vocabarena.vocabulary.ContentStatus;
import com.vocabarena.vocabulary.VocabularyItem;
import com.vocabarena.vocabulary.VocabularyRecord;
import com.vocabarena.vocabulary.jdbc.VocabularyRepository;
import java.security.SecureRandom;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** M3.2–M3.6: Flyway schema + CSV import at startup + query + quiz + battle engine, on a real PostgreSQL. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class VocabularyDatabaseIntegrationTest {

    @Autowired
    VocabularyRepository repository;

    @Test
    void publishedWordsImportedAtStartupProduceAPlayableBattleQuiz() {
        List<VocabularyItem> pool = repository.findPublished("test-fixture", CefrLevel.A1);
        assertEquals(20, pool.size(), "the DRAFT fixture row must not be served");

        List<QuizQuestion> quiz = QuestionGenerator.generate(pool, TranslationDirection.VI_TO_EN, 15, 4,
                new SecureRandom());
        Match match = new Match(BattleConfig.DEFAULT, quiz.stream().map(QuizQuestion::toBattleQuestion).toList(),
                "alice", "bob");

        assertEquals(15, quiz.size());
        assertEquals(com.vocabarena.battle.domain.MatchStatus.CREATED, match.status());
    }

    @Test
    void draftRowsAreNeverServedToPlayers() {
        assertTrue(repository.findPublished("test-fixture", CefrLevel.A1).stream()
                .noneMatch(i -> i.id().equals("fixture-goat")), "fixture-goat is DRAFT");
    }

    @Test
    void publishedSeedContentIsServed() {
        assertTrue(repository.findPublished("food", CefrLevel.A2).size() >= 15);
    }

    @Test
    void allMeaningsSurviveTheRoundTripInOrder() {
        VocabularyItem pig = repository.findPublished("test-fixture", CefrLevel.A1).stream()
                .filter(i -> i.id().equals("fixture-pig")).findFirst().orElseThrow();

        assertEquals(List.of("con lợn", "con heo", "lợn", "heo"), pig.vietnameseMeanings());
    }

    @Test
    void importingTheSameRowsAgainUpdatesInsteadOfDuplicating() {
        VocabularyItem changed = new VocabularyItem("fixture-cat", "cat", List.of("con mèo", "mèo", "miêu"),
                CefrLevel.A1, "test-fixture");

        repository.upsertAll(List.of(new VocabularyRecord(changed, ContentStatus.PUBLISHED)));
        repository.upsertAll(List.of(new VocabularyRecord(changed, ContentStatus.PUBLISHED)));

        List<VocabularyItem> pool = repository.findPublished("test-fixture", CefrLevel.A1);
        assertEquals(20, pool.size());
        assertTrue(pool.contains(changed));
    }
}
