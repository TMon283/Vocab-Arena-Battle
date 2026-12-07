---
type: adr
id: ADR-005
status: Accepted
date: 2026-12-06
source: repo/docs/adr/ADR-005-vocabulary-source.md
---

# ADR-005 — Vocabulary source, editorial workflow and CEFR mapping

## Context
M3 needs real vocabulary: an English word, accepted Vietnamese meanings, a CEFR level and a topic. The data must be legal to use in a commercial product for 10–18 year olds, and every question must have exactly one correct answer (SAD FR-VOC-004/005).

## Findings (checked 2026-12-06 — the owner should read the original terms before launch)
- **CEFR-J Vocabulary Profile v1.5** (Tono Laboratory, TUFS) is distributed through the Open Language Profiles repository on GitHub. The repository states that the CEFR-J vocabulary and grammar datasets may be used for research and commercial purposes free of charge, provided the dataset is cited properly. The same repository also offers the *Octanove Vocabulary Profile C1/C2*.
- **English Vocabulary Profile** (Cambridge) is free for teachers to look up, but its terms of use restrict reuse by other organisations. **Not suitable** as our data source.
- Neither list contains **Vietnamese meanings**. These have to be written for this project.

## Options
1. **CEFR-J for English headwords and levels + project-written Vietnamese meanings** (recommended).
2. Write the whole list by hand, with levels assigned by teacher judgement. Slower and less consistent.
3. Generate everything with AI. Not acceptable alone: SAD §3.2 forbids unvalidated AI content in live matches.

## Recommendation
- Take English headwords and CEFR levels from **CEFR-J v1.5**, with the required citation in `content/vocabulary/SOURCES.md` and on the app's About/credits page.
- An editor writes the Vietnamese meanings, accepted alternative meanings and topic tags. AI may produce **drafts only**; a human reviews every row before it is published.
- Store the content as CSV in the repository: `content/vocabulary/<topic>.csv` with columns `id, english, meanings (separated by |), cefr, topic, status`. A loader imports `status=published` rows.
- **MVP size:** about 6 topics × A1–A2, around 300 words, for ages 10–15 first. B1+ and academic vocabulary come later.
- **Quality gate (automated):** every topic × level bucket must yield 15 questions from `QuestionGenerator`. It already refuses ambiguous wrong options (shared meanings), so a bucket that is too small or too synonym-heavy fails the build instead of reaching players.

## Consequences
- Content work (writing Vietnamese meanings) is the critical path of M3, not code.
- Attribution must ship with the product.

## Status
**Accepted by the owner on 2026-12-06.** M3.4 starts with a draft seed of 2 topics (animals, food) to prove the pipeline.

**Implementation note:** the content files live in `backend/src/main/resources/content/vocabulary/` so they ship inside the backend jar. Format and workflow: [[backend/src/main/resources/content/vocabulary/CONTENT_GUIDE|CONTENT_GUIDE]].
