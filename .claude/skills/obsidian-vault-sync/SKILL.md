---
name: obsidian-vault-sync
description: Synchronize Vocab Arena project documentation with the user's existing Obsidian vault without changing its structure.
---

# Obsidian Vault Sync

1. Read `.claude/project.local.md` for `OBSIDIAN_VAULT_PATH`. If missing, ask for the path before attempting filesystem operations.
2. Inspect the vault's existing folders, MOCs, naming conventions and frontmatter. Do not reorganize.
3. Identify the existing Vocab Arena project MOC. If none exists, propose a small folder and MOC; ask before creating folders in a personal vault.
4. Keep repository docs as source of truth. Copy or summarize only the changed sections into corresponding vault notes and add a `source: repo/docs/...` property.
5. Add wikilinks among Product Overview, SAD, GDD Battle System, GDD Character System v1.0, Architecture, Data Model, API/WebSocket Contracts, ADRs, QA and Roadmap.
6. Never use Character System v1.1 Anime Crossover. Link only the original v1.0 character system.
7. Never store credentials, tokens, private user data or `.env` contents.
8. Report exact vault files read/written. If filesystem permission is unavailable, create sync-ready files in `docs/obsidian-sync/` instead.
