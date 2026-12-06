---
type: adr
id: ADR-015
status: Accepted
date: 2026-12-06
source: repo/docs/adr/ADR-015-claude-tooling-policy.md
---

# ADR-015 — Claude plugin and skill usage policy

## Context
Discovery checked which plugins, connectors and local MCP servers are actually available (see [[PROJECT_DISCOVERY_REPORT]] §5).

## Decision (owner, 2026-12-06)
| Tool | Use for |
|---|---|
| Superpowers | Priority for brainstorming, planning, TDD and debugging (plus review and verification) |
| Ponytail | When its actual capability fits the task (minimal changes, code review/audit) |
| Graphify | Dependency and module-relationship analysis, once code exists |
| Figma | UI/UX design and handoff |
| Vercel | Frontend preview/deployment, **only after owner approval** |
| Unity, Unreal, roblox-dev | **Not used** with the current Phaser architecture |

The rules in CLAUDE.md §8 still apply: inspect the tools before use, never install plugins or edit global config without approval, and never claim an integration is connected without checking.

## Consequences
- Headroom and the local Roblox Studio and Blender MCP servers are not part of the workflow. Blender may be reconsidered only if the art pipeline decision (M7.1) chooses 3D→2D rendering, via a new ADR.
