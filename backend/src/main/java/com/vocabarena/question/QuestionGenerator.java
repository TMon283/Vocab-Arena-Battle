package com.vocabarena.question;

import com.vocabarena.vocabulary.VocabularyItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Builds a quiz from a curated pool (already filtered by topic and level). Wrong options come from the same pool and
 * never share an accepted meaning with the target word, so every question has exactly one correct answer.
 */
public final class QuestionGenerator {

    private QuestionGenerator() {
    }

    /**
     * @param random use {@code new SecureRandom()} in production so the correct position cannot be predicted;
     *               a seeded {@code Random} gives repeatable quizzes in tests
     */
    public static List<QuizQuestion> generate(List<VocabularyItem> pool, TranslationDirection direction, int count,
                                              int optionCount, Random random) {
        List<VocabularyItem> candidates = new ArrayList<>(pool);
        Collections.shuffle(candidates, random);
        List<QuizQuestion> quiz = new ArrayList<>();
        Set<String> askedWords = new HashSet<>();
        for (VocabularyItem target : candidates) {
            if (quiz.size() == count) {
                break;
            }
            if (askedWords.contains(norm(target.english()))) {
                continue;
            }
            List<String> wrongTexts = pickWrongTexts(target, candidates, direction, optionCount - 1, random);
            if (wrongTexts.size() < optionCount - 1) {
                continue; // not enough unambiguous wrong options for this word
            }
            askedWords.add(norm(target.english()));
            quiz.add(build("q" + (quiz.size() + 1), target, direction, wrongTexts, random));
        }
        if (quiz.size() < count) {
            throw new IllegalArgumentException("need " + count + " usable words with " + (optionCount - 1)
                    + " unambiguous wrong options each, found " + quiz.size());
        }
        return quiz;
    }

    private static List<String> pickWrongTexts(VocabularyItem target, List<VocabularyItem> pool,
                                               TranslationDirection direction, int needed, Random random) {
        List<VocabularyItem> others = new ArrayList<>(pool);
        Collections.shuffle(others, random);
        Set<String> targetMeanings = normAll(target.vietnameseMeanings());
        Set<String> usedTexts = new HashSet<>(Set.of(norm(display(target, direction))));
        List<String> picked = new ArrayList<>();
        for (VocabularyItem other : others) {
            if (picked.size() == needed) {
                break;
            }
            boolean ambiguous = norm(other.english()).equals(norm(target.english()))
                    || !Collections.disjoint(targetMeanings, normAll(other.vietnameseMeanings()));
            String text = display(other, direction);
            if (!ambiguous && usedTexts.add(norm(text))) {
                picked.add(text);
            }
        }
        return picked;
    }

    private static QuizQuestion build(String id, VocabularyItem target, TranslationDirection direction,
                                      List<String> wrongTexts, Random random) {
        String correctText = display(target, direction);
        List<String> texts = new ArrayList<>(wrongTexts);
        texts.add(correctText);
        Collections.shuffle(texts, random);
        List<QuizOption> options = new ArrayList<>();
        String correctId = null;
        for (int i = 0; i < texts.size(); i++) {
            QuizOption option = new QuizOption(id + "-o" + (i + 1), texts.get(i));
            options.add(option);
            if (texts.get(i).equals(correctText)) {
                correctId = option.id();
            }
        }
        String prompt = direction == TranslationDirection.EN_TO_VI ? target.english() : target.vietnameseMeanings().get(0);
        return new QuizQuestion(id, target.id(), direction, prompt, options, correctId);
    }

    /**
     * ADR-022: the same questions in a fresh order, each with its options in a fresh order. Ids are kept, so grading
     * and storage still refer to the original question and option.
     */
    public static List<QuizQuestion> shuffledCopy(List<QuizQuestion> questions, Random random) {
        List<QuizQuestion> out = new ArrayList<>();
        for (QuizQuestion q : questions) {
            List<QuizOption> options = new ArrayList<>(q.options());
            Collections.shuffle(options, random);
            out.add(new QuizQuestion(q.id(), q.vocabularyItemId(), q.direction(), q.prompt(), options,
                    q.correctOptionId()));
        }
        Collections.shuffle(out, random);
        return out;
    }

    /** The text a word contributes as an answer option in this direction. */
    private static String display(VocabularyItem item, TranslationDirection direction) {
        return direction == TranslationDirection.EN_TO_VI ? item.vietnameseMeanings().get(0) : item.english();
    }

    private static String norm(String s) {
        return s.strip().toLowerCase(Locale.ROOT);
    }

    private static Set<String> normAll(List<String> values) {
        Set<String> out = new HashSet<>();
        values.forEach(v -> out.add(norm(v)));
        return out;
    }
}
