package com.vocabarena.vocabulary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class VocabularyCsvTest {

    private static final String HEADER = "id,english,meanings,cefr,topic,status\n";

    @Test
    void parsesARowWithSeveralMeaningsSeparatedByPipes() {
        List<VocabularyRecord> rows = VocabularyCsv.parse("animals.csv",
                HEADER + "animals-pig,pig,con lợn|con heo,A1,animals,published\n");

        assertEquals(List.of(new VocabularyRecord(
                new VocabularyItem("animals-pig", "pig", List.of("con lợn", "con heo"), CefrLevel.A1, "animals"),
                ContentStatus.PUBLISHED)), rows);
    }

    @Test
    void acceptsExcelStyleFilesWithBomWindowsLineEndingsSpacesAndBlankLines() {
        String excel = "﻿" + HEADER.replace("\n", "\r\n")
                + " animals-cat , cat , con mèo | mèo , A1 , animals , DRAFT \r\n\r\n";

        VocabularyRecord row = VocabularyCsv.parse("animals.csv", excel).get(0);

        assertEquals("animals-cat", row.item().id());
        assertEquals(List.of("con mèo", "mèo"), row.item().vietnameseMeanings());
        assertEquals(ContentStatus.DRAFT, row.status());
    }

    @Test
    void wrongHeaderIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> VocabularyCsv.parse("food.csv", "id,word\nx,y\n"));
        assertTrue(e.getMessage().contains("food.csv"), e.getMessage());
    }

    @Test
    void aCommaInsideAFieldIsReportedWithItsLineNumber() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> VocabularyCsv.parse("food.csv", HEADER
                        + "food-tea,tea,trà,A1,food,DRAFT\n"
                        + "food-rice,rice,gạo, cơm,A1,food,DRAFT\n"));
        assertTrue(e.getMessage().contains("food.csv line 3"), e.getMessage());
    }

    @Test
    void unknownLevelOrStatusIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> VocabularyCsv.parse("f.csv", HEADER + "f-a,apple,táo,A7,food,DRAFT\n"));
        assertThrows(IllegalArgumentException.class,
                () -> VocabularyCsv.parse("f.csv", HEADER + "f-a,apple,táo,A1,food,LIVE\n"));
    }

    @Test
    void emptyMeaningIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> VocabularyCsv.parse("f.csv", HEADER + "f-a,apple,táo||trái táo,A1,food,DRAFT\n"));
    }

    @Test
    void duplicateIdsAreRejectedAcrossFiles() {
        List<VocabularyRecord> a = VocabularyCsv.parse("a.csv", HEADER + "x-1,cat,mèo,A1,animals,DRAFT\n");
        List<VocabularyRecord> b = VocabularyCsv.parse("b.csv", HEADER + "x-1,dog,chó,A1,animals,DRAFT\n");

        assertThrows(IllegalArgumentException.class, () -> VocabularyCsv.requireUniqueIds(
                java.util.stream.Stream.concat(a.stream(), b.stream()).toList()));
    }
}
