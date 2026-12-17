package com.vocabarena.question;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vocabarena.battle.domain.AnswerOutcome;
import com.vocabarena.battle.domain.BattleConfig;
import com.vocabarena.battle.domain.BattleEvent;
import com.vocabarena.battle.domain.Match;
import com.vocabarena.vocabulary.CefrLevel;
import com.vocabarena.vocabulary.VocabularyItem;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class QuestionGeneratorTest {

    @Test
    void generatesFifteenQuestionsFromFifteenDifferentWords() {
        List<QuizQuestion> questions = generate(pool(20), TranslationDirection.EN_TO_VI, 1);

        assertEquals(15, questions.size());
        assertEquals(15, questions.stream().map(QuizQuestion::vocabularyItemId).distinct().count());
        assertEquals(15, questions.stream().map(QuizQuestion::id).distinct().count());
    }

    @Test
    void englishToVietnameseShowsTheWordAndOffersFourDistinctMeaningsWithOneCorrect() {
        Map<String, VocabularyItem> byId = byId(pool(20));

        for (QuizQuestion q : generate(pool(20), TranslationDirection.EN_TO_VI, 2)) {
            VocabularyItem item = byId.get(q.vocabularyItemId());
            assertEquals(item.english(), q.prompt());
            assertEquals(4, q.options().size());
            assertEquals(4, q.options().stream().map(QuizOption::id).distinct().count());
            assertEquals(4, q.options().stream().map(o -> norm(o.text())).distinct().count());
            assertEquals(item.vietnameseMeanings().get(0), textOf(q, q.correctOptionId()));
        }
    }

    @Test
    void vietnameseToEnglishShowsTheMeaningAndOffersEnglishWords() {
        Map<String, VocabularyItem> byId = byId(pool(20));

        for (QuizQuestion q : generate(pool(20), TranslationDirection.VI_TO_EN, 3)) {
            VocabularyItem item = byId.get(q.vocabularyItemId());
            assertEquals(item.vietnameseMeanings().get(0), q.prompt());
            assertEquals(item.english(), textOf(q, q.correctOptionId()));
        }
    }

    @Test
    void wrongOptionsNeverShareAMeaningWithTheTargetWord() {
        List<VocabularyItem> pool = new ArrayList<>(pool(14));
        pool.add(item("big", "lớn"));
        pool.add(item("large", " Lớn ", "rộng"));                  // synonym of big, different case/spacing
        pool.add(item("bank", "ngân hàng", "bờ sông"));
        pool.add(item("riverside", "bờ sông"));                     // shares a second meaning of bank
        Map<String, VocabularyItem> byEnglish = pool.stream()
                .collect(Collectors.toMap(VocabularyItem::english, Function.identity()));
        Map<String, VocabularyItem> byId = byId(pool);

        for (long seed = 0; seed < 200; seed++) {
            for (TranslationDirection direction : TranslationDirection.values()) {
                for (QuizQuestion q : generate(pool, direction, seed)) {
                    VocabularyItem target = byId.get(q.vocabularyItemId());
                    Set<String> targetMeanings = normAll(target.vietnameseMeanings());
                    for (QuizOption o : q.options()) {
                        if (o.id().equals(q.correctOptionId())) {
                            continue;
                        }
                        Set<String> distractorMeanings = direction == TranslationDirection.EN_TO_VI
                                ? Set.of(norm(o.text()))
                                : normAll(byEnglish.get(o.text()).vietnameseMeanings());
                        assertTrue(java.util.Collections.disjoint(targetMeanings, distractorMeanings),
                                "ambiguous option '" + o.text() + "' for " + target.english() + " (" + direction + ")");
                    }
                }
            }
        }
    }

    @Test
    void correctAnswerIsNotAlwaysInTheSamePosition() {
        Set<Integer> positions = new HashSet<>();
        for (QuizQuestion q : generate(pool(20), TranslationDirection.EN_TO_VI, 4)) {
            positions.add(q.options().stream().map(QuizOption::id).toList().indexOf(q.correctOptionId()));
        }

        assertTrue(positions.size() >= 3, "positions used: " + positions);
    }

    @Test
    void sameRandomSeedGivesTheSameQuestions() {
        assertEquals(generate(pool(20), TranslationDirection.EN_TO_VI, 7),
                generate(pool(20), TranslationDirection.EN_TO_VI, 7));
    }

    @Test
    void poolSmallerThanTheQuestionCountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> generate(pool(14), TranslationDirection.EN_TO_VI, 1));
    }

    @Test
    void wordsWithoutEnoughUnambiguousWrongOptionsAreNotUsed() {
        List<VocabularyItem> allSynonyms = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            allSynonyms.add(item("word" + i, "giống nhau"));
        }

        assertThrows(IllegalArgumentException.class,
                () -> generate(allSynonyms, TranslationDirection.EN_TO_VI, 1));
    }

    @Test
    void theSameEnglishWordListedTwiceIsAskedAtMostOnce() {
        List<VocabularyItem> pool = new ArrayList<>(pool(15));
        pool.add(new VocabularyItem("v-word1-again", "Word1", List.of("nghĩa khác"), CefrLevel.A1, "other topic"));

        for (long seed = 0; seed < 50; seed++) {
            List<QuizQuestion> questions = generate(pool, TranslationDirection.EN_TO_VI, seed);
            assertEquals(15, questions.stream().map(q -> norm(q.prompt())).distinct().count(), "seed " + seed);
        }
    }

    @Test
    void vocabularyItemNeedsAtLeastOneMeaning() {
        assertThrows(IllegalArgumentException.class,
                () -> new VocabularyItem("v1", "cat", List.of(), CefrLevel.A1, "animals"));
    }

    @Test
    void generatedQuestionsPlugIntoTheBattleEngine() {
        List<QuizQuestion> quiz = generate(pool(20), TranslationDirection.EN_TO_VI, 5);
        Match match = new Match(BattleConfig.DEFAULT, quiz.stream().map(QuizQuestion::toBattleQuestion).toList(),
                "alice", "bob");
        Instant t0 = Instant.parse("2026-12-06T12:00:00Z");
        match.start(t0);

        List<BattleEvent> events = match.submitAnswer("r1", "alice", 1, quiz.get(0).correctOptionId(),
                t0.plusSeconds(2));

        assertTrue(events.stream().anyMatch(e -> e instanceof BattleEvent.AnswerRecorded a
                && a.outcome() == AnswerOutcome.CORRECT));
        assertFalse(quiz.get(0).toBattleQuestion().optionIds().isEmpty());
    }

    @Test
    void shuffledCopyKeepsQuestionsAndIdsButReordersThem() {
        List<QuizQuestion> quiz = generate(pool(20), TranslationDirection.EN_TO_VI, 5);

        List<QuizQuestion> copy = QuestionGenerator.shuffledCopy(quiz, new Random(6));

        Map<String, QuizQuestion> original = quiz.stream()
                .collect(Collectors.toMap(QuizQuestion::id, Function.identity()));
        assertEquals(original.keySet(), copy.stream().map(QuizQuestion::id).collect(Collectors.toSet()));
        assertFalse(copy.stream().map(QuizQuestion::id).toList().equals(quiz.stream().map(QuizQuestion::id).toList()),
                "question order changes");
        boolean anyOptionMoved = false;
        for (QuizQuestion q : copy) {
            QuizQuestion o = original.get(q.id());
            assertEquals(new HashSet<>(o.options()), new HashSet<>(q.options()));
            assertEquals(o.correctOptionId(), q.correctOptionId());
            assertEquals(o.prompt(), q.prompt());
            anyOptionMoved |= !o.options().equals(q.options());
        }
        assertTrue(anyOptionMoved, "option order changes");
    }

    // --- helpers ---

    static List<QuizQuestion> generate(List<VocabularyItem> pool, TranslationDirection direction, long seed) {
        return QuestionGenerator.generate(pool, direction, 15, 4, new Random(seed));
    }

    static List<VocabularyItem> pool(int size) {
        List<VocabularyItem> items = new ArrayList<>();
        for (int i = 1; i <= size; i++) {
            items.add(item("word" + i, "nghĩa " + i));
        }
        return items;
    }

    static VocabularyItem item(String english, String... meanings) {
        return new VocabularyItem("v-" + english, english, List.of(meanings), CefrLevel.A1, "test");
    }

    static Map<String, VocabularyItem> byId(List<VocabularyItem> items) {
        return items.stream().collect(Collectors.toMap(VocabularyItem::id, Function.identity()));
    }

    static String textOf(QuizQuestion q, String optionId) {
        return q.options().stream().filter(o -> o.id().equals(optionId)).findFirst().orElseThrow().text();
    }

    static String norm(String s) {
        return s.strip().toLowerCase(Locale.ROOT);
    }

    static Set<String> normAll(List<String> values) {
        return values.stream().map(QuestionGeneratorTest::norm).collect(Collectors.toSet());
    }
}
