# Vocab Arena — Claude + Obsidian Project Starter

## Included

- `CLAUDE.md` — project-level instructions for Claude Code.
- `.claude/settings.json` — minimal read-only permission baseline; approve writes and shell commands interactively.
- `.claude/rules/` — gameplay, architecture and Obsidian rules.
- `.claude/skills/obsidian-vault-sync/SKILL.md` — reusable vault synchronization workflow.
- `docs/SYSTEM_ANALYSIS_AND_DESIGN.md` — detailed system analysis and design.
- `docs/VOCAB_ARENA_GDD_BATTLE_SYSTEM_v1.0.md` — copied authoritative battle GDD.
- `docs/VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v1.0.md` — copied original character GDD v1.0.
- `obsidian-template/` — proposed vault graph and synchronization guidance.

## Important character-source decision

The active Character System is **v1.0** (Akira, Yuna, Ren, Sora). The Anime Crossover v1.1 file is deliberately not included and must not be used for implementation.

## Setup

1. Extract this folder into the root of the existing Vocab Arena repository, or copy the files into the repository after reviewing existing files. Do not overwrite existing project files blindly.
2. Merge `CLAUDE.md` with any existing root instructions rather than replacing valuable project-specific instructions.
3. Copy `.claude/project.local.example.md` to `.claude/project.local.md`; set your local Obsidian vault path. Add the local file to `.gitignore`.
4. Open Claude Code in the repository root.
5. Ask Claude to perform repository discovery only first. Example prompt:

   "Read CLAUDE.md and the docs it references. Inspect the repository and available Claude skills/MCP integrations. Do not modify code yet. Compare the current repo with the SAD, report the actual stack, missing modules, conflicting decisions and a prioritized implementation plan. Use only Character System v1.0. If the Obsidian vault path is configured, inspect its existing Vocab Arena notes without reorganizing anything."

6. Review the discovery report. Approve the stack and ADRs before implementation.
7. Implement one vertical slice at a time, starting with vocabulary/question domain and then private room + realtime battle.

## Plugin guidance

The screenshot shows Figma, Find skills, Headroom skill, Ponytail, roblox-dev, skill-creator, Superpowers, Unity, Unreal Engine Skills and Vercel. The files describe when each is relevant. The screenshot does not prove that Claude Code MCP servers are configured. Claude must inspect actual tools and skill instructions at runtime. Do not auto-install or invoke irrelevant game-engine plugins.
