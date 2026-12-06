---
type: test-report
project: Vocab Arena
milestone: M3.5 — Question generator (pure Java)
date: 2026-12-06
source: repo/docs/testing/M3_QUESTION_GENERATOR_TESTS.md
---

# M3 — Vocabulary, question generator and database: test coverage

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

## M3.2–M3.4 — content files, CSV import, PostgreSQL

| Rule | Test | Runs where |
|---|---|---|
| CSV: meanings split by `\|`; status case-insensitive | `VocabularyCsvTest.parsesARowWithSeveralMeaningsSeparatedByPipes` | cloud + Gradle |
| CSV from Excel: BOM, CRLF, spaces, blank lines | `VocabularyCsvTest.acceptsExcelStyleFiles…` | cloud + Gradle |
| Wrong header / comma inside a field (with line number) / bad level or status / empty meaning / duplicate ids across files → error | `VocabularyCsvTest.*` | cloud + Gradle |
| Every shipped content file parses; ids unique; the main seed is really read | `SeedContentTest.everyContentFileParsesAndIdsAreUniqueAcrossFiles` | cloud + Gradle |
| **Quality gate:** every PUBLISHED topic × level yields 15 unambiguous questions in both directions | `SeedContentTest.everyPublishedTopicAndLevelCanProduceAFullUnambiguousQuiz` | cloud + Gradle |
| Flyway schema + import at startup + published-only query → playable battle quiz | `VocabularyDatabaseIntegrationTest.publishedWordsImportedAtStartupProduceAPlayableBattleQuiz` | **Gradle only, Docker required** |
| DRAFT rows are never served | `VocabularyDatabaseIntegrationTest.draftRowsAreNeverServedToPlayers` | Gradle + Docker |
| Published seed content is served (food A2 ≥ 15) | `VocabularyDatabaseIntegrationTest.publishedSeedContentIsServed` | Gradle + Docker |
| All meanings round-trip in order (`TEXT[]`) | `VocabularyDatabaseIntegrationTest.allMeaningsSurviveTheRoundTripInOrder` | Gradle + Docker |
| Re-import updates instead of duplicating | `VocabularyDatabaseIntegrationTest.importingTheSameRowsAgainUpdatesInsteadOfDuplicating` | Gradle + Docker |
| Spring context starts with DB + Flyway | `VocabArenaApplicationTests.contextLoads` | Gradle + Docker |

**Quality gate dry-run (2026-12-06):** with every A1 row of `animals.csv` (18) and `food.csv` (24) switched to PUBLISHED, the gate passes. Publishing the A2 rows (3 words per topic) makes it fail, as designed.

**Status (2026-12-06 22:30, owner's machine, `.\gradlew.bat test`, Docker 29.6.1, Testcontainers 2.0.5):** ✅ **67/67 tests pass**, 0 skipped. Flyway applied V1. The startup import loaded 69 rows from 3 files (animals 21, food 27, test fixture 21).
