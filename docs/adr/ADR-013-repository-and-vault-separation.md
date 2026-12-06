---
type: adr
id: ADR-013
status: Accepted (amended 2026-12-06)
date: 2026-12-06
source: repo/docs/adr/ADR-013-repository-and-vault-separation.md
---

# ADR-013 — Repository location, Git and the Obsidian vault

## Context
Discovery found the docs inside `D:\Project\Vocab Arena Battle\Vocab Arena Battle OV`. That folder is also the Obsidian vault (`.obsidian/`) and was not under Git.

## History
- **2026-12-06 (first decision):** source code in a separate repository at `C:\Projects\VocabArena` (no spaces), with docs mirrored to the vault. **Superseded the same day.**
- **2026-12-06 (amendment, owner):** "do it in this folder". The repository and the vault are the same folder.

## Decision (current)
- **Repository root = Obsidian vault:** `D:\Project\Vocab Arena Battle\Vocab Arena Battle OV`.
- Keep the vault's existing structure. Never delete, move or rename notes without approval.
- `git init` is allowed. The existing files were inspected before initialising (see [[PROJECT_DISCOVERY_REPORT]] §3).
- Never commit `.env`, credentials, personal data or personal Obsidian configuration (`.obsidian/` is ignored entirely).
- Source code lives in subfolders of the same root: `backend/` (M1a), `frontend/` (M1b), `contracts/` (M4), `infra/` (M3).

## Consequences
- ✅ There is **one copy** of each document: notes in `docs/` are both repository docs and vault notes, so they cannot drift.
- ✅ The Obsidian graph sees ADRs and docs directly. Code folders are visible in Obsidian too, but they contain no `.md` notes except READMEs.
- ⚠️ The path contains spaces. Always quote paths in scripts. Gradle Wrapper and npm handle quoted paths, but if a tool breaks on spaces, record it and consider a junction or symlink without spaces. Do not move the vault.
- ⚠️ `build/`, `.gradle/`, `node_modules/` and `.next/` are created inside the vault folder. They are git-ignored, and Obsidian ignores non-Markdown files, so they do not appear in the graph. Large folders such as `node_modules/` can be excluded under Obsidian → Settings → Files & Links → Excluded files, at the owner's discretion.
- `.claude/project.local.md` stays local and is git-ignored. Its `PROJECT_ROOT` should equal the vault path.
