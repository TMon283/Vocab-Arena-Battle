package com.vocabarena.practice;

/** Result of one practice answer. {@code correctOptionId} is revealed only after the question is answered. */
public record PracticeAnswer(int questionNumber, String selectedOptionId, boolean correct, String correctOptionId) {
}
