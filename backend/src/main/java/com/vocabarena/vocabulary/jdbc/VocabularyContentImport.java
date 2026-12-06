package com.vocabarena.vocabulary.jdbc;

import com.vocabarena.vocabulary.VocabularyCsv;
import com.vocabarena.vocabulary.VocabularyRecord;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

/** Imports content/vocabulary/*.csv into PostgreSQL at startup. A malformed file stops the app (fail fast). */
@Component
public class VocabularyContentImport implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(VocabularyContentImport.class);

    private final VocabularyRepository repository;

    public VocabularyContentImport(VocabularyRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        List<VocabularyRecord> all = new ArrayList<>();
        Resource[] files = new PathMatchingResourcePatternResolver().getResources("classpath*:content/vocabulary/*.csv");
        for (Resource file : files) {
            all.addAll(VocabularyCsv.parse(file.getFilename(), file.getContentAsString(StandardCharsets.UTF_8)));
        }
        VocabularyCsv.requireUniqueIds(all);
        repository.upsertAll(all);
        log.info("Imported {} vocabulary rows from {} file(s)", all.size(), files.length);
    }
}
