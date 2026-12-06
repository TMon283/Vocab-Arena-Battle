-- ADR-005 / ADR-016: curated vocabulary imported from content/vocabulary/*.csv
-- shortcut: one topic per row (a word in two topics = two rows with different ids); add a topic map table if editors need multi-topic tags.
CREATE TABLE vocabulary_items (
    id          VARCHAR(80)  PRIMARY KEY,
    english     VARCHAR(120) NOT NULL,
    meanings_vi TEXT[]       NOT NULL CHECK (cardinality(meanings_vi) > 0),
    cefr_level  VARCHAR(2)   NOT NULL CHECK (cefr_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    topic       VARCHAR(50)  NOT NULL,
    status      VARCHAR(20)  NOT NULL CHECK (status IN ('DRAFT', 'PUBLISHED', 'RETIRED')),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_vocabulary_published_topic_level
    ON vocabulary_items (topic, cefr_level)
    WHERE status = 'PUBLISHED';
