package com.vocabarena.vocabulary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.vocabarena.question.QuestionGenerator;
import com.vocabarena.question.TranslationDirection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Quality gate for the real content files shipped with the backend (ADR-005). */
class SeedContentTest {

    @Test
    void everyContentFileParsesAndIdsAreUniqueAcrossFiles() throws Exception {
        List<VocabularyRecord> all = loadAll();

        assertFalse(all.isEmpty());
        assertFalse(all.stream().noneMatch(r -> r.item().id().startsWith("animals-")), "main seed must be read");
        VocabularyCsv.requireUniqueIds(all);
    }

    @Test
    void everyPublishedTopicAndLevelCanProduceAFullUnambiguousQuiz() throws Exception {
        Map<String, List<VocabularyItem>> buckets = loadAll().stream()
                .filter(r -> r.status() == ContentStatus.PUBLISHED)
                .map(VocabularyRecord::item)
                .collect(Collectors.groupingBy(i -> i.topic() + "/" + i.level()));

        for (Map.Entry<String, List<VocabularyItem>> bucket : buckets.entrySet()) {
            for (TranslationDirection direction : TranslationDirection.values()) {
                for (long seed = 0; seed < 20; seed++) {
                    assertEquals(15, QuestionGenerator.generate(bucket.getValue(), direction, 15, 4,
                            new Random(seed)).size(), bucket.getKey() + " " + direction);
                }
            }
        }
    }

    /** Reads every content/vocabulary folder on the classpath (main seed and, under Gradle, the test fixture). */
    static List<VocabularyRecord> loadAll() throws Exception {
        List<VocabularyRecord> all = new ArrayList<>();
        for (java.net.URL url : java.util.Collections.list(
                SeedContentTest.class.getClassLoader().getResources("content/vocabulary"))) {
            try (Stream<Path> files = Files.list(Path.of(url.toURI()))) {
                for (Path f : files.filter(p -> p.toString().endsWith(".csv")).sorted().toList()) {
                    all.addAll(VocabularyCsv.parse(f.getFileName().toString(),
                            Files.readString(f, StandardCharsets.UTF_8)));
                }
            }
        }
        return all;
    }
}
