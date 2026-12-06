package com.vocabarena.vocabulary;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reads curated vocabulary CSV (ADR-005): {@code id,english,meanings,cefr,topic,status}, meanings separated by
 * {@code |}. Deliberately strict: no quoting, so a comma inside a field fails with its line number instead of
 * silently shifting columns.
 */
public final class VocabularyCsv {

    static final String HEADER = "id,english,meanings,cefr,topic,status";

    private VocabularyCsv() {
    }

    public static List<VocabularyRecord> parse(String sourceName, String content) {
        String[] lines = content.replace("﻿", "").split("\r?\n");
        if (lines.length == 0 || !lines[0].strip().equalsIgnoreCase(HEADER)) {
            throw new IllegalArgumentException(sourceName + ": first line must be '" + HEADER + "'");
        }
        List<VocabularyRecord> records = new ArrayList<>();
        for (int i = 1; i < lines.length; i++) {
            if (!lines[i].isBlank()) {
                records.add(parseLine(lines[i], sourceName + " line " + (i + 1)));
            }
        }
        requireUniqueIds(records);
        return records;
    }

    public static void requireUniqueIds(List<VocabularyRecord> records) {
        Set<String> seen = new HashSet<>();
        for (VocabularyRecord r : records) {
            if (!seen.add(r.item().id())) {
                throw new IllegalArgumentException("duplicate vocabulary id: " + r.item().id());
            }
        }
    }

    private static VocabularyRecord parseLine(String line, String where) {
        String[] f = Arrays.stream(line.split(",", -1)).map(String::strip).toArray(String[]::new);
        if (f.length != 6) {
            throw new IllegalArgumentException(where + ": expected 6 fields but found " + f.length
                    + " (commas are not allowed inside a field; separate meanings with |)");
        }
        try {
            List<String> meanings = Arrays.stream(f[2].split("\\|", -1)).map(String::strip).toList();
            VocabularyItem item = new VocabularyItem(f[0], f[1], meanings, CefrLevel.valueOf(f[3].toUpperCase(Locale.ROOT)), f[4]);
            if (f[4].isBlank()) {
                throw new IllegalArgumentException("topic is empty");
            }
            return new VocabularyRecord(item, ContentStatus.valueOf(f[5].toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(where + ": " + e.getMessage(), e);
        }
    }
}
