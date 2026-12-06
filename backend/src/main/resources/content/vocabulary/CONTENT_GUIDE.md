---
type: guide
project: Vocab Arena
source: repo/backend/src/main/resources/content/vocabulary/CONTENT_GUIDE.md
---

# Vocabulary content guide (ADR-005)

Files: `backend/src/main/resources/content/vocabulary/<topic>.csv`, UTF-8. They are imported into PostgreSQL every time the backend starts. The import is idempotent: it inserts new rows and updates rows whose id already exists.

## Format

```
id,english,meanings,cefr,topic,status
food-pig,pig,con lợn|con heo|lợn|heo,A1,animals,DRAFT
```

| Column | Rule |
|---|---|
| `id` | Unique across **all** files, never reused. Pattern `<topic>-<word>`. |
| `english` | Headword as listed in CEFR-J. |
| `meanings` | Every **accepted** Vietnamese meaning, separated by `\|`. The **first** one is shown to players. List regional variants too (lợn / heo). |
| `cefr` | CEFR level **taken from CEFR-J v1.5** (A1, A2, B1, B2; C1/C2 from the Octanove profile). |
| `topic` | Lower-case topic code, e.g. `animals`, `food`. |
| `status` | `DRAFT` (not shown to players), `PUBLISHED` or `RETIRED`. |

**No commas inside a field.** The build fails and reports the line number. Excel is fine: a BOM, CRLF line endings and extra spaces are all accepted.

## Workflow

1. Add rows as `DRAFT`. AI may draft meanings, but a person checks every row: spelling, tone marks, and whether the meaning suits a 10–18 year old.
2. Make sure each meaning cannot also be the answer to another word in the same topic. If two words share a meaning (bread / sandwich → "bánh mì"), list that meaning on **both** words. The generator then never offers one as a wrong option for the other.
3. Change `DRAFT` to `PUBLISHED`.
4. Run `.\gradlew.bat test`. `SeedContentTest` checks that every file parses, and that every **published** topic × level group can produce 15 unambiguous questions. A group with fewer than 15 usable words fails the build.

## Sources and attribution

English headwords and CEFR levels: **The CEFR-J Wordlist Version 1.5**, compiled by Yukio Tono, Tono Laboratory, Tokyo University of Foreign Studies (TUFS). Obtained from https://github.com/openlanguageprofiles/olp-en-cefrj. Free for research and commercial use with proper citation; copyright belongs to Tono Laboratory at TUFS. This attribution must also appear in the app's About/credits page.

Vietnamese meanings and topic assignments: written by the Vocab Arena project.

## Seed status (2026-12-06)

The owner extended both files and **approved them for publishing on 2026-12-06**. The meanings were AI-drafted and the owner approved the files as a whole, not row by row; a later row-by-row skim is still recommended. Levels were checked against CEFR-J v1.5.

| Topic | A1 | A2 | B1 |
|---|---|---|---|
| animals | 20 — PUBLISHED | 4 — DRAFT (needs ≥ 15) | 12 — DRAFT (needs ≥ 15) |
| food | 38 — PUBLISHED | 24 — PUBLISHED | — |

- CEFR-J lists very few animals at A2. That group stays DRAFT until enough words exist; adding B1 animals needs 3 more words.
- Left out on purpose:
  - *noodle* (not in CEFR-J), *giraffe* (B1), *goat* (B2);
  - *bat* (animal or sports bat), *fly* (mainly a verb in CEFR-J);
  - *hamburger* (same word as *burger*), *meal* (too general next to breakfast/lunch/dinner).
- Shared meanings declared on both words, so they never appear as wrong options for each other:
  - cookie/biscuit → "bánh quy";
  - burger/sandwich → "bánh mì kẹp";
  - bread/sandwich → "bánh mì".
