package com.vocabarena.practice;

import com.vocabarena.question.QuizOption;
import com.vocabarena.question.QuizQuestion;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Solo practice (SAD journey A): untimed, server-graded, one answer per question. */
public final class PracticeSession {

    private final String id;
    private final List<QuizQuestion> questions;
    private final Instant createdAt;
    private final Map<Integer, PracticeAnswer> answers = new HashMap<>();

    public PracticeSession(String id, List<QuizQuestion> questions, Instant createdAt) {
        this.id = id;
        this.questions = List.copyOf(questions);
        this.createdAt = createdAt;
    }

    public String id() {
        return id;
    }

    public List<QuizQuestion> questions() {
        return questions;
    }

    public Instant createdAt() {
        return createdAt;
    }

    /** The first answer to a question is final; repeating it returns the stored result. */
    public synchronized PracticeAnswer answer(int questionNumber, String optionId) {
        if (questionNumber < 1 || questionNumber > questions.size()) {
            throw new IllegalArgumentException("no question " + questionNumber);
        }
        PracticeAnswer previous = answers.get(questionNumber);
        if (previous != null) {
            return previous;
        }
        QuizQuestion q = questions.get(questionNumber - 1);
        if (q.options().stream().map(QuizOption::id).noneMatch(id -> id.equals(optionId))) {
            throw new IllegalArgumentException("option " + optionId + " is not part of question " + questionNumber);
        }
        PracticeAnswer result = new PracticeAnswer(questionNumber, optionId, q.correctOptionId().equals(optionId),
                q.correctOptionId());
        answers.put(questionNumber, result);
        return result;
    }

    public synchronized int correctCount() {
        return (int) answers.values().stream().filter(PracticeAnswer::correct).count();
    }

    public synchronized boolean isComplete() {
        return answers.size() == questions.size();
    }
}
