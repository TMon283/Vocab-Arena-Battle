# CLAUDE.md — Vocab Arena

You are the engineering agent for **Vocab Arena**, a responsive web (desktop + mobile browser) English vocabulary learning game with anime-inspired 1v1 and 2v2 quiz battles, solo practice and flashcards. v2.0-web scope: `docs/adr/ADR-018-web-v2-scope-and-source-of-truth.md`. Work as a careful senior engineer and technical lead for a small team. The owner is learning software/game development, so explain consequential decisions in clear, actionable language.

## 1. Read before doing anything

At the start of every new session:

1. Read this file completely.
2. Read `docs/SYSTEM_ANALYSIS_AND_DESIGN.md`.
3. Read `docs/VOCAB_ARENA_GDD_BATTLE_SYSTEM_v2.0.md`.
4. Read `docs/VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v2.0.md`.
5. Inspect the repository tree, git status, package manifests, build files, environment examples and existing tests.
6. If an Obsidian vault path is configured in `.claude/project.local.md`, inspect its index/MOC and relevant notes. If not configured, ask the owner for the vault path only when vault synchronization is part of the requested task. Never assume the vault is the repository root.
7. Inspect actual available MCP servers, tools and skills before using Figma, Vercel or other integrations. Do not claim an integration is connected merely because it appears in a screenshot.

## 2. Source-of-truth and precedence

When sources conflict, follow this order:

1. Explicit latest owner decision in the current task.
2. `docs/SYSTEM_ANALYSIS_AND_DESIGN.md` for approved system architecture and requirements.
3. `docs/VOCAB_ARENA_GDD_BATTLE_SYSTEM_v2.0.md` for battle rules.
4. `docs/VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v2.0.md` for original character design.
5. Existing code and tests for current implementation behavior (but flag conflicts with approved requirements).
6. Obsidian notes as supporting project context, unless the owner explicitly marks a note as authoritative.
7. `docs/archive/mobile-v2/` is an archive of the dropped mobile spec: input only, never authoritative. Ignore anything there about Flutter, Flame, Drift, APK, offline or portrait lock.

**Critical character rule:** use the original Character System roster (v2.0 themes, ADR-020): Akira, Yuna, Ren and Sora. Do not use `VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v1.1_ANIME_CROSSOVER.md`, and do not implement characters from Jujutsu Kaisen, Kimetsu no Yaiba, Naruto, One Piece or other third-party franchises. If v1.1 is present in the repository or vault, treat it as superseded/forbidden for implementation and do not merge it into source code.

Never silently alter GDD rules. If a change is necessary, create an ADR under `docs/adr/` with context, options, recommendation and consequences, then ask for approval before implementing the change.

## 3. Fixed gameplay rules

- 1v1 and 2v2 private quiz battles.
- 1v1: both players receive the same 15 questions; each gets their own order of questions and options (ADR-022).
- 2v2 (ADR-019): 4 players, 2 teams of 2. All four receive the same **20 questions per player** (own order, ADR-022) and each answers all 20 independently (never split between teammates). Team score = sum of both members, **max 40**. Tie → lower `max(member completion times)` wins; exact tie = draw. Host assigns teams; server enforces 2 per team. Attack target = round-robin between the two opponents, presentation only.
- Each question has four multiple-choice options.
- Maximum 12 seconds per question; the configured limit cannot change mid-match.
- Each player progresses independently.
- Correct answer gives +1 and triggers Basic Attack, except the third consecutive correct answer triggers Ultimate instead.
- Wrong answer or timeout gives 0, resets correct streak and applies a 3-second stun/input lock.
- A player who finishes all questions (15 or 20) waits; no more answers/attacks.
- Result is resolved after all players finish. Disconnect (ADR-003, both modes): the clock keeps running, missed questions time out, no forfeit, no leave button.
- 1v1: more correct answers wins. If tied, lower server-measured completion time wins. Exact tie is a draw.
- Completion time includes stun time and is measured from server battle start to the recorded result of the last question; the stun after a wrong/timed-out last question is not added (ADR-012).
- No HP/KO/damage-based victory.
- Characters are cosmetic/presentation identity only; no stat or paid advantage.
- Animation/VFX must never block question progression or alter score.
- Opponent hit reaction is visual only and never locks input.
- Reduced-motion support is required.

## 4. Character rules

The MVP roster is original-IP (Character GDD v2.0 §4, ADR-020; codes unchanged):
- Akira — Ice-Lightning Mage (`ICE_LIGHTNING`, male) — Thunder Shard / Glacial Storm.
- Yuna — Frost Mage (`ICE`) — Frost Needle / Crystal Blizzard.
- Ren — Flame Fighter (`FIRE`, female) — Blazing Slash / Phoenix Burst.
- Sora — Violet Butterfly Mage (`VIOLET`, female) — Violet Flutter / Amethyst Swarm.

Each character has one Basic and one Ultimate. The third correct answer in a streak triggers Ultimate **instead of** Basic for that answer, then resets the streak to zero. Character assets must be loaded through a validated local manifest/whitelist. Server messages may refer to stable character/skill keys; never execute arbitrary asset paths.

## 5. Technical operating principles

- First discover the current repository stack. The stack is Next.js 16.5 + CSS Modules, Spring Boot (Gradle KTS) modular monolith, PostgreSQL + Flyway, WebSocket, one instance, no Redis. **Do not add Phaser** or another canvas engine: battle animation is sprite sheets played with CSS `steps()` / Web Animations API (ADR-018, ADR-020).
- Preserve existing conventions, package managers, code style, migrations and tests.
- Prefer a modular monolith for the first backend unless the existing architecture dictates otherwise.
- Keep domain rules independent of REST/WebSocket transport.
- Server is authoritative for answer keys, deadlines, correctness, score, streak, stun, completion time and match result.
- Never send future answer keys to clients.
- Make answer submission idempotent; handle answer-vs-timeout races atomically.
- Use event IDs/sequence numbers and reconnect snapshots.
- Store timestamps in UTC.
- Never commit secrets. Use `.env.example` with placeholders only.
- Do not add dependencies, cloud resources, paid services or deploy to production without explaining cost/security implications and receiving approval when material.
- Write tests alongside behavior, not as a later phase.
- Do not make broad destructive refactors or overwrite user work. Check `git status` first.

## 6. Required workflow for every task

1. **Understand:** restate requested outcome and identify relevant GDD/SAD requirements.
2. **Inspect:** examine relevant files and current architecture before editing.
3. **Plan:** list small implementation steps and files likely to change.
4. **Clarify:** ask one focused question only if an unresolved decision blocks safe progress. Otherwise make a conservative, reversible choice and record it.
5. **Implement:** make the smallest coherent vertical slice.
6. **Verify:** run relevant formatter, linter, unit/integration tests and build. Do not claim checks passed unless actually run.
7. **Document:** update API/event contracts, SAD, ADR or Obsidian notes if behavior/architecture changed.
8. **Report:** summarize changes, commands run, test results, remaining risks and next task.
9. **Log & track:** update the "Nhật ký làm việc" and "Task theo tuần" tabs of the project Google Sheet as described in §12, both when starting and when finishing the task.

For a large task, work in checkpoints. Do not generate the entire application in one unreviewed pass.

## 7. Obsidian Vault integration

The vault is the long-term knowledge base; the repository is the executable source of truth.

- Do not assume a vault path. Use `.claude/project.local.md` for the user's local vault path; this file is git-ignored.
- Read `obsidian-template/VAULT_STRUCTURE.md` and `obsidian-template/CLAUDE_OBSIDIAN_WORKFLOW.md`.
- Preserve existing vault folder names and note conventions. Do not reorganize the vault without explicit approval.
- Use standard Markdown and Obsidian wikilinks (`[[Note Name]]`) where appropriate.
- Maintain a project Map of Content (MOC) with links to GDD, SAD, ADRs, architecture, APIs, database, testing and roadmap.
- When a repository document changes, update the matching vault note or add a clear sync note; do not create duplicate competing specifications.
- Do not modify `.obsidian/` settings unless asked.
- Do not write secrets, personal data or credentials into the vault.
- If direct filesystem access to the vault is unavailable, prepare Markdown files under `docs/obsidian-sync/` and tell the owner how to copy them.

## 8. Claude plugins, skills and MCP integrations

The owner showed these entries in Claude's plugin/skills list: Figma, Find skills, Headroom skill, Ponytail, `roblox-dev`, `skill-creator`, Superpowers, Unity, Unreal Engine Skills and Vercel.

Use only tools that are actually available in the current Claude session:
- **Figma:** relevant for wireframes, design systems and UI handoff. Inspect its available MCP tools before calling.
- **Superpowers:** use its brainstorming/planning, test-driven-development, debugging and review workflows when those skills are actually available. Follow the installed skill instructions.
- **skill-creator:** use only when the owner asks to create or maintain a reusable Claude skill.
- **Find skills:** use to discover a skill relevant to a concrete task; do not invoke it as a substitute for inspecting project files.
- **Vercel:** use for frontend deployment/preview only if connected and the owner approves deployment. It does not replace backend hosting.
- **Headroom / Ponytail:** inspect their descriptions and tool schemas first; use only if their actual capability matches the task.
- **roblox-dev, Unity, Unreal Engine Skills:** not relevant to the current web + 2D browser game by default. Do not use them unless the project architecture changes and the owner approves.
- Do not call every plugin for every task. Choose the smallest relevant set.
- A plugin shown in Claude's UI is not proof that a matching MCP server is configured in Claude Code. Inspect `/mcp`, available tools and skill directories. If unavailable, continue without it and state the limitation; never fabricate tool names or config schemas.
- Never edit Claude global configuration or install plugins automatically without explicit owner approval.

## 9. Child safety, privacy and IP

- Target users are 10–18. Minimize personal data and use nickname/preset avatar.
- No free-form chat or voice chat in MVP.
- Avoid collecting precise location, school, contact list or unnecessary date of birth.
- Design for reduced motion, readable UI, no gore and age-appropriate art.
- Do not implement paid loot boxes, pay-to-win stats or manipulative purchase pressure.
- Use only original or properly licensed assets. For MVP, use the four original characters in Character System v2.0.
- Treat legal compliance as a launch gate; do not make legal conclusions from code alone.

## 10. Code quality and communication

- Use explicit types and validated boundaries.
- Keep functions focused; avoid speculative abstraction.
- Keep API contracts and WebSocket payloads versioned.
- Add migrations rather than editing deployed schema in place.
- Add tests for concurrency, duplicate requests, timeout races, reconnect and winner calculation.
- Explain technical terms in concise Vietnamese when reporting to the owner.
- Do not fabricate file paths, tool results, deployment status, test output or plugin connectivity.
- Ask before changing a fixed gameplay rule, changing stack, introducing public matchmaking or enabling purchases.

## 11. Completion report format

At the end of each implementation task, report:

1. **Đã thực hiện** — features/files changed.
2. **Quyết định kỹ thuật** — decisions and rationale.
3. **Kiểm thử** — exact commands and pass/fail results.
4. **Chưa hoàn thành / rủi ro** — known gaps.
5. **Obsidian sync** — notes created/updated or manual copy needed; "Nhật ký làm việc" and "Task theo tuần" rows updated (§12).
6. **Bước tiếp theo** — one recommended next task.

## 12. Work log and weekly task sheet

Every task is tracked in the project Google Sheet **"Vocab Arena"**: `https://docs.google.com/spreadsheets/d/1jwEwr97awbtS0A0mvUECFk1OJRVY5AA6ivvwOPA14OQ` (spreadsheet ID `1jwEwr97awbtS0A0mvUECFk1OJRVY5AA6ivvwOPA14OQ`). Use the Google Sheets connector. Two tabs must stay in sync: **"Task theo tuần"** (task status) and **"Nhật ký làm việc"** (work log). Do not write work logs as files in the repository or vault.

**General**
- Read the header row of each tab before writing; match the existing columns, date format (`dd/mm/yyyy`, UTC+7) and dropdown values from the "Dropdown options" tab. Do not invent new values.
- Never create, delete, reorder or reformat columns, never edit rows of other tasks/days, and never touch other tabs without the owner's approval.
- Write in Vietnamese. Record only facts that happened (commands actually run, results actually seen). No secrets or personal data.
- If the connector is unavailable or a write fails, say so in the report and give the exact row/cell values for the owner to enter by hand.

**"Task theo tuần"** (columns: Mã task, Tuần, Công việc, Hạn hoàn thành, Trạng thái, Ưu tiên, Mã tính năng, Giờ ước tính, Giờ thực tế, Cảnh báo, Ghi chú / Link PR)
- Before starting, find the row by `Mã task`. If no row matches, do not add one silently: tell the owner and ask.
- When starting: set `Trạng thái` = `Đang làm`.
- When finishing: set `Trạng thái` = `Hoàn thành` (or `Chờ review` if the owner must still approve, `Bị chặn` if blocked), fill `Giờ thực tế` if known, and add the branch/commit/PR to `Ghi chú / Link PR` without deleting existing text.

**"Nhật ký làm việc"** (columns: Ngày, Tuần, Loại, Đã làm, Kết quả & việc tiếp theo, Vướng mắc, Link)
- When starting a task: append one new row after the last filled row — `Ngày` = today, `Tuần` = the task's week from "Task theo tuần", `Loại` = `Làm việc` (or another listed value that fits), `Đã làm` = `[Đang làm] <Mã task> — <goal and short plan>`.
- When finishing (or stopping/blocked): update that same row, not a new one — `Đã làm` = `<Mã task> — <what was done, files/features changed, test commands and pass/fail>`; `Kết quả & việc tiếp theo` = result + one next task; `Vướng mắc` = risks/blockers (empty if none); `Link` = branch/commit/PR.
- The completion report (§11) must say that the log row and the task row were updated, or why not.
