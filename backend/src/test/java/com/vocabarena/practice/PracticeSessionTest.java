package com.vocabarena.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vocabarena.question.QuizOption;
import com.vocabarena.question.QuizQuestion;
import com.vocabarena.question.TranslationDirection;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

class PracticeSessionTest {

    static final Instant T0 = Instant.parse("2026-12-06T12:00:00Z");

    /** Question n: options qn-o1..qn-o4, the correct one is qn-o2. */
    static List<QuizQuestion> questions(int count) {
        List<QuizQuestion> list = new ArrayList<>();
        for (int n = 1; n <= count; n++) {
            String q = "q" + n;
            list.add(new QuizQuestion(q, "v" + n, TranslationDirection.EN_TO_VI, "word" + n,
                    List.of(new QuizOption(q + "-o1", "a"), new QuizOption(q + "-o2", "b"),
                            new QuizOption(q + "-o3", "c"), new QuizOption(q + "-o4", "d")), q + "-o2"));
        }
        return list;
    }

    @Test
    void gradesAnswersOnTheServerAndRevealsTheCorrectOptionOnlyAfterAnswering() {
        PracticeSession session = new PracticeSession("s1", questions(3), T0);

        PracticeAnswer wrong = session.answer(1, "q1-o4");
        PracticeAnswer right = session.answer(2, "q2-o2");

        assertEquals(new PracticeAnswer(1, "q1-o4", false, "q1-o2"), wrong);
        assertEquals(new PracticeAnswer(2, "q2-o2", true, "q2-o2"), right);
        assertEquals(1, session.correctCount());
    }

    @Test
    void answeringTheSameQuestionAgainReturnsTheFirstResult() {
        PracticeSession session = new PracticeSession("s1", questions(3), T0);
        PracticeAnswer first = session.answer(1, "q1-o4");

        PracticeAnswer again = session.answer(1, "q1-o2");

        assertEquals(first, again);
        assertEquals(0, session.correctCount());
    }

    @Test
    void unknownQuestionOrOptionIsRejected() {
        PracticeSession session = new PracticeSession("s1", questions(3), T0);

        assertThrows(IllegalArgumentException.class, () -> session.answer(4, "q4-o1"));
        assertThrows(IllegalArgumentException.class, () -> session.answer(1, "q2-o1"));
        assertThrows(IllegalArgumentException.class, () -> session.answer(1, null));
    }

    @Test
    void sessionIsCompleteWhenEveryQuestionIsAnswered() {
        PracticeSession session = new PracticeSession("s1", questions(2), T0);
        session.answer(1, "q1-o2");
        assertFalse(session.isComplete());

        session.answer(2, "q2-o1");

        assertTrue(session.isComplete());
    }

    @Test
    void storeFindsSessionsAndForgetsThemAfterTheyExpire() {
        PracticeSessionStore store = new PracticeSessionStore(Duration.ofHours(2), 100);
        store.add(new PracticeSession("s1", questions(1), T0), T0);

        assertEquals("s1", store.get("s1", T0.plus(Duration.ofMinutes(119))).id());
        assertThrows(NoSuchElementException.class, () -> store.get("s1", T0.plus(Duration.ofMinutes(121))));
        assertThrows(NoSuchElementException.class, () -> store.get("nope", T0));
    }

    @Test
    void storeNeverHoldsMoreThanItsCapacity() {
        PracticeSessionStore store = new PracticeSessionStore(Duration.ofHours(2), 2);
        store.add(new PracticeSession("s1", questions(1), T0), T0);
        store.add(new PracticeSession("s2", questions(1), T0.plusSeconds(1)), T0.plusSeconds(1));

        store.add(new PracticeSession("s3", questions(1), T0.plusSeconds(2)), T0.plusSeconds(2));

        assertEquals(2, store.size());
        assertThrows(NoSuchElementException.class, () -> store.get("s1", T0.plusSeconds(3)), "oldest is dropped");
    }
}
