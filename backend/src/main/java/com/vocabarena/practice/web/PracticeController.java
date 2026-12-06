package com.vocabarena.practice.web;

import com.vocabarena.practice.PracticeAnswer;
import com.vocabarena.practice.PracticeSession;
import com.vocabarena.question.TranslationDirection;
import com.vocabarena.vocabulary.CefrLevel;
import com.vocabarena.vocabulary.VocabularyBucket;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Solo practice API, contract: docs/api/PRACTICE_API.md. The answer key never leaves the server before answering. */
@RestController
@RequestMapping("/api/v1/practice")
public class PracticeController {

    private final PracticeService practice;

    public PracticeController(PracticeService practice) {
        this.practice = practice;
    }

    record StartRequest(String topic, CefrLevel level, TranslationDirection direction) {
    }

    record OptionView(String id, String text) {
    }

    record QuestionView(int number, String prompt, List<OptionView> options) {
    }

    record SessionView(String sessionId, TranslationDirection direction, List<QuestionView> questions) {
    }

    record AnswerRequest(int questionNumber, String optionId) {
    }

    @GetMapping("/options")
    List<VocabularyBucket> options() {
        return practice.options();
    }

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    SessionView start(@RequestBody StartRequest request) {
        if (request.topic() == null || request.topic().isBlank() || request.level() == null
                || request.direction() == null) {
            throw new IllegalArgumentException("topic, level and direction are required");
        }
        PracticeSession session = practice.start(request.topic(), request.level(), request.direction());
        List<QuestionView> questions = new java.util.ArrayList<>();
        for (int i = 0; i < session.questions().size(); i++) {
            var q = session.questions().get(i);
            questions.add(new QuestionView(i + 1, q.prompt(),
                    q.options().stream().map(o -> new OptionView(o.id(), o.text())).toList()));
        }
        return new SessionView(session.id(), request.direction(), questions);
    }

    @PostMapping("/sessions/{sessionId}/answers")
    PracticeAnswer answer(@PathVariable String sessionId, @RequestBody AnswerRequest request) {
        return practice.answer(sessionId, request.questionNumber(), request.optionId());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(NoSuchElementException.class)
    ResponseEntity<Map<String, String>> notFound(NoSuchElementException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
    }
}
