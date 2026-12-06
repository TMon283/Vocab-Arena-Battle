package com.vocabarena.vocabulary.jdbc;

import com.vocabarena.vocabulary.CefrLevel;
import com.vocabarena.vocabulary.VocabularyBucket;
import com.vocabarena.vocabulary.VocabularyItem;
import com.vocabarena.vocabulary.VocabularyRecord;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class VocabularyRepository {

    private final JdbcClient jdbc;

    public VocabularyRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Insert or update by id; running the same import twice changes nothing. */
    @Transactional
    public void upsertAll(List<VocabularyRecord> records) {
        for (VocabularyRecord r : records) {
            VocabularyItem i = r.item();
            jdbc.sql("""
                    INSERT INTO vocabulary_items (id, english, meanings_vi, cefr_level, topic, status, updated_at)
                    VALUES (:id, :english, string_to_array(:meanings, '|'), :level, :topic, :status, now())
                    ON CONFLICT (id) DO UPDATE SET
                        english = EXCLUDED.english, meanings_vi = EXCLUDED.meanings_vi,
                        cefr_level = EXCLUDED.cefr_level, topic = EXCLUDED.topic,
                        status = EXCLUDED.status, updated_at = now()
                    """)
                    .param("id", i.id())
                    .param("english", i.english())
                    .param("meanings", String.join("|", i.vietnameseMeanings())) // '|' cannot occur inside a meaning
                    .param("level", i.level().name())
                    .param("topic", i.topic())
                    .param("status", r.status().name())
                    .update();
        }
    }

    /** The pool for one quiz: published words of a topic and level (ADR-005). */
    public List<VocabularyItem> findPublished(String topic, CefrLevel level) {
        return jdbc.sql("""
                        SELECT id, english, meanings_vi, cefr_level, topic FROM vocabulary_items
                        WHERE status = 'PUBLISHED' AND topic = :topic AND cefr_level = :level
                        ORDER BY id
                        """)
                .param("topic", topic)
                .param("level", level.name())
                .query((rs, row) -> new VocabularyItem(
                        rs.getString("id"),
                        rs.getString("english"),
                        List.of((String[]) rs.getArray("meanings_vi").getArray()),
                        CefrLevel.valueOf(rs.getString("cefr_level")),
                        rs.getString("topic")))
                .list();
    }

    /** Topic × level groups with at least {@code minWords} published words (smaller groups cannot fill a quiz). */
    public List<VocabularyBucket> findPlayableBuckets(int minWords) {
        return jdbc.sql("""
                        SELECT topic, cefr_level, count(*) AS words FROM vocabulary_items
                        WHERE status = 'PUBLISHED'
                        GROUP BY topic, cefr_level
                        HAVING count(*) >= :min
                        ORDER BY topic, cefr_level
                        """)
                .param("min", minWords)
                .query((rs, row) -> new VocabularyBucket(rs.getString("topic"),
                        CefrLevel.valueOf(rs.getString("cefr_level")), rs.getInt("words")))
                .list();
    }
}
