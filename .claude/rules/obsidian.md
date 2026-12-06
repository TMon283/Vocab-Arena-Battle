# Obsidian documentation rules

- Repository docs are executable-project source of truth; Obsidian is the linked knowledge base.
- Never assume vault location; read `.claude/project.local.md` if present.
- Preserve the user's existing vault structure and naming.
- Use wikilinks only for notes known to exist or being created in the same change.
- Maintain a project MOC and links to GDD, SAD, ADRs, architecture, API, database, QA and roadmap.
- Do not change `.obsidian/` configuration or reorganize notes without approval.
- If vault access is unavailable, create sync-ready Markdown under `docs/obsidian-sync/`.
