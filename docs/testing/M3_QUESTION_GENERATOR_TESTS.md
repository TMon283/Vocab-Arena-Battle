---
type: test-report
project: Vocab Arena
milestone: M3.5 — Question generator (pure Java)
date: 2026-12-06
source: repo/docs/testing/M3_QUESTION_GENERATOR_TESTS.md
---

# M3.5 — Question generator: test coverage

Code: `com.vocabarena.vocabulary` (`VocabularyItem`, `CefrLevel`) and `com.vocabarena.question` (`QuestionGenerator`, `QuizQuestion`, `QuizOption`, `TranslationDirection`). These packages are pure Java, with no database yet. Tests: `backend/src/test/java/com/vocabarena/question/QuestionGeneratorTest.java` (11 tests).

| Rule | Test |
|---|---|
| 15 questions from 15 different words | `generatesFifteenQuestionsFromFifteenDifferentWords` |
| EN→VI: prompt = word; 4 distinct options; correct = first meaning | `englishToVietnameseShowsTheWord…` |
| VI→EN: prompt = meaning; correct = English word | `vietnameseToEnglishShowsTheMeaning…` |
| **No ambiguous wrong option**: a wrong option never shares any accepted meaning with the target (synonyms, case and spacing differences, second meanings); 200 seeds × both directions | `wrongOptionsNeverShareAMeaningWithTheTargetWord` |
| Same English word listed twice (e.g. in two topics) is asked once | `theSameEnglishWordListedTwiceIsAskedAtMostOnce` |
| Correct answer position varies | `correctAnswerIsNotAlwaysInTheSamePosition` |
| Same seed → same quiz (repeatable tests) | `sameRandomSeedGivesTheSameQuestions` |
| Pool too small → error | `poolSmallerThanTheQuestionCountIsRejected` |
| Words without 3 unambiguous wrong options are skipped; not enough usable words → error | `wordsWithoutEnoughUnambiguousWrongOptionsAreNotUsed` |
| Item needs at least one meaning | `vocabularyItemNeedsAtLeastOneMeaning` |
| Output plugs into the M2 battle engine (`toBattleQuestion`) | `generatedQuestionsPlugIntoTheBattleEngine` |

**Mutation checks:** each of these deliberate bugs made a test fail:
- removing the shared-meaning check;
- allowing a duplicate word;
- removing the option shuffle (correct answer always last).

**Production note:** pass `new SecureRandom()` so the correct position cannot be predicted. Tests use a seeded `Random`.

**Where it ran:** 53/53 tests (M2 + M3.5) in Claude's cloud sandbox with a JUnit stand-in. The authoritative run is `.\gradlew.bat test`.
