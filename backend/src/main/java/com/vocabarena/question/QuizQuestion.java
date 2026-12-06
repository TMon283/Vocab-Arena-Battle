package com.vocabarena.question;

import com.vocabarena.battle.domain.Question;
import java.util.List;

/** Display content of one question. The battle engine only needs ids, see {@link #toBattleQuestion()}. */
public record QuizQuestion(String id, String vocabularyItemId, TranslationDirection direction, String prompt,
                           List<QuizOption> options, String correctOptionId) {

    public QuizQuestion {
        options = List.copyOf(options);
    }

    public Question toBattleQuestion() {
        return new Question(id, options.stream().map(QuizOption::id).toList(), correctOptionId);
    }
}
