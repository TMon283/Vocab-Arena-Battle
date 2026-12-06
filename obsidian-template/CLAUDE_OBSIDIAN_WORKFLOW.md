# Claude + Obsidian Workflow

## Session start
1. Read root `CLAUDE.md`.
2. Read current repository GDD/SAD.
3. Read `.claude/project.local.md` if present.
4. Inspect the Obsidian vault's existing Vocab Arena MOC and linked notes.
5. Summarize relevant decisions and unresolved conflicts before coding.

## During implementation
- Keep source code and repo docs in the project repository.
- Use vault notes for long-lived explanations, decisions, diagrams and navigation.
- When code changes affect behavior, update repo docs first, then sync corresponding vault note.
- Link notes using `[[Note Title]]`; do not create broken wikilinks.
- Keep architecture decisions in ADR format: Context, Decision, Alternatives, Consequences, Status.

## Session end
- Update MOC links if new notes were created.
- Record implementation status, tests, open decisions and next action.
- Report any notes that could not be synced.
