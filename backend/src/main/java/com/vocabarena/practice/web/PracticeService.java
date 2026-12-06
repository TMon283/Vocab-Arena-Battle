package com.vocabarena.practice.web;

import com.vocabarena.practice.PracticeAnswer;
import com.vocabarena.practice.PracticeSession;
import com.vocabarena.practice.PracticeSessionStore;
import com.vocabarena.question.QuestionGenerator;
import com.vocabarena.question.TranslationDirection;
import com.vocabarena.vocabulary.CefrLevel;
import com.vocabarena.vocabulary.VocabularyBucket;
import com.vocabarena.vocabulary.jdbc.VocabularyRepository;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class PracticeService {

    static final int QUESTIONS_PER_SESSION = 10;
    /** Same bar as the content quality gate (ADR-005): a group must be able to fill a 15-question battle. */
    static final int MIN_WORDS_PER_GROUP = 15;

    private final VocabularyRepository vocabulary;
    private final PracticeSessionStore store = new PracticeSessionStore(Duration.ofHours(2), 10_000);
    private final SecureRandom random = new SecureRandom(); // correct-option position must not be predictable

    public PracticeService(VocabularyRepository vocabulary) {
        this.vocabulary = vocabulary;
    }

    public List<VocabularyBucket> options() {
        return vocabulary.findPlayableBuckets(MIN_WORDS_PER_GROUP);
    }

    public PracticeSession start(String topic, CefrLevel level, TranslationDirection direction) {
        PracticeSession session = new PracticeSession(UUID.randomUUID().toString(),
                QuestionGenerator.generate(vocabulary.findPublished(topic, level), direction, QUESTIONS_PER_SESSION, 4,
                        random),
                Instant.now());
        store.add(session, Instant.now());
        return session;
    }

    public PracticeAnswer answer(String sessionId, int questionNumber, String optionId) {
        return store.get(sessionId, Instant.now()).answer(questionNumber, optionId);
    }
}
