---
type: adr
id: ADR-013
status: Accepted (amended 2026-12-07)
date: 2026-12-06
source: repo/docs/adr/ADR-013-repository-and-vault-separation.md
---

# ADR-013 — Repository location, Git and the Obsidian vault

## Context
Discovery found the docs inside `D:\Project\Vocab Arena Battle\Vocab Arena Battle OV`. That folder is also the Obsidian vault (`.obsidian/`) and was not under Git.

## History
- **2026-12-06 (first decision):** source code in a separate repository at `C:\Projects\VocabArena` (no spaces), with docs mirrored to the vault. **Superseded the same day.**
- **2026-12-06 (amendment, owner):** "do it in this folder". The repository and the vault are the same folder.
- **2026-12-07 (amendment, owner-approved):** Consequences corrected after the Obsidian vault audit; excluding generated folders in Obsidian is now mandatory.

## Decision (current)
- **Repository root = Obsidian vault:** `D:\Project\Vocab Arena Battle\Vocab Arena Battle OV`.
- Keep the vault's existing structure. Never delete, move or rename notes without approval.
- `git init` is allowed. The existing files were inspected before initialising (see [[PROJECT_DISCOVERY_REPORT]] §3).
- Never commit `.env`, credentials, personal data or personal Obsidian configuration (`.obsidian/` is ignored entirely).
- Source code lives in subfolders of the same root: `backend/` (M1a), `frontend/` (M1b), `contracts/` (M4), `infra/` (M3).

## Consequences
- ✅ There is **one copy** of each document: notes in `docs/` are both repository docs and vault notes, so they cannot drift.
- ✅ The Obsidian graph sees ADRs and docs directly. Code folders are visible in Obsidian too. Outside generated folders they hold only a few `.md` notes (READMEs and `backend/src/main/resources/content/vocabulary/CONTENT_GUIDE.md`).
- ⚠️ The path contains spaces. Always quote paths in scripts. Gradle Wrapper and npm handle quoted paths, but if a tool breaks on spaces, record it and consider a junction or symlink without spaces. Do not move the vault.
- ⚠️ `build/`, `.gradle/`, `node_modules/` and `.next/` are created inside the vault folder and are git-ignored. Obsidian skips dot-folders (`.gradle/`, `.next/`) but **indexes every other `.md` file**. The 2026-12-07 vault audit found 1,467 Markdown files in `frontend/node_modules/` (751 of them Next.js docs) and a Gradle copy of `CONTENT_GUIDE.md` in `backend/build/`. They added about 1,650 nodes to the graph (718 orphans, 183 unresolved links) and made `[[CONTENT_GUIDE]]` ambiguous.
- **Rule (mandatory):** generated folders that are not dot-folders must be listed in Obsidian → Settings → Files and links → Excluded files. Current list: `frontend/node_modules/`, `backend/build/`. Add any new one (for example `contracts/node_modules/`, `dist/`, `out/`, `coverage/`) when it first appears. `.obsidian/` is git-ignored, so set this once on every machine that opens the vault.
- `.claude/project.local.md` stays local and is git-ignored. Its `PROJECT_ROOT` should equal the vault path.
