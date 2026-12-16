---
type: adr
id: ADR-020
status: Accepted
date: 2026-12-16
source: repo/docs/adr/ADR-020-roster-and-art-pipeline.md
---

# ADR-020 — New roster themes and the Blender → sprite → CSS art pipeline

## Context
On 2026-12-16 the owner sent turnaround sheets for the four original characters (`docs/archive/mobile-v2/art/`). They change the element, title and gender of Akira, Ren and Sora. Yuna returns to Character GDD v1.0 (the mobile ADR-MOB-019 "moon witch" is cancelled; ADR-MOB-016 mobile art direction was deleted). Blender models are already in progress. Characters stay presentation only.

## Decision (owner, 2026-12-16)

| `code` | Title / element | Gender | Element enum | Archetype | Basic / Ultimate |
|---|---|---|---|---|---|
| `akira` | Ice-Lightning Mage | M | `ICE_LIGHTNING` | `MAGE` | **Thunder Shard** `thunder_shard` / **Glacial Storm** `glacial_storm` (new) |
| `yuna` | Frost Mage | F | `ICE` | `MAGE` | Frost Needle `frost_needle` / Crystal Blizzard `crystal_blizzard` (kept) |
| `ren` | Flame Fighter | F | `FIRE` | `FIGHTER` | Blazing Slash `blazing_slash` / Phoenix Burst `phoenix_burst` (moved from Akira) |
| `sora` | Violet Butterfly Mage | F | `VIOLET` | `MAGE` | **Violet Flutter** `violet_flutter` / **Amethyst Swarm** `amethyst_swarm` (new) |

Enum codes, archetypes and the four new skill names were proposed by Claude in the design ([[2026-12-16-web-v2-design]] §7); the owner may rename them before the V5 migration is written.

- Character codes `akira/yuna/ren/sora` stay stable, so locked characters in old matches remain valid.
- Elements are a visual label only: **no counters, no stats, no advantage**. Mirror picks allowed.
- The turnaround sheets are the design reference. The Blender models already made are **kept as they are**; there is no clause requiring outfit changes.
- **Art pipeline:** model in Blender (toon shading + Line Art outline) → render each animation state to a sprite sheet → strip/atlas PNG/WebP → played with CSS `steps()` / Web Animations API. No Phaser, no canvas engine.
- The client maps keys to files only through a whitelisted manifest with a generic fallback (SAD FR-CHAR-007/008 unchanged).
- Minimum states for MVP: Idle, Basic, Ultimate, Stun, Hit; missing states (Intro, Victory, Defeat, Draw) fall back to Idle.

## Rejected
- Keeping the v1.0 themes (Fire / Wind / Light) — they no longer match the art the owner is producing.
- PixiJS/Phaser canvas for VFX — extra dependency and a React↔canvas bridge for a solo developer.

## Consequences (code phase, not this change)
- Migration **V5** (never edit V1–V4): widen the `element` CHECK to include `ICE_LIGHTNING`, `VIOLET`; update title/archetype/short_bio/element of `akira`, `ren`, `sora`; move `blazing_slash` and `phoenix_burst` to `ren` with `ren_*` animation/sfx keys; delete `gale_dash`, `tempest_spiral`, `lumen_shot`, `stellar_nova`; insert the four new skills.
- Must change with it: `frontend/src/features/characters/api.ts` (element enum + labels), `RoomsApp.test.tsx`, `RoomApiIntegrationTest.java` (asserts `stellar_nova` and Akira's `phoenix_burst`), `docs/api/BATTLE_API.md`.
- **Open risks:** (1) outfits versus a 10–18 audience — `CLAUDE.md` §9, SAD BR-017 and Character GDD Pillar D still require age-appropriate art; the legal/safety review ([[ADR_INDEX|ADR-008]]) may require changes before release. (2) Provenance of the reference images (possibly AI-generated) stays on the risk list. (3) The Blender folder `asset/characters/Yuna` contains the violet-witch design, which is now **Sora** — confirm the folder name.

## Status
**Accepted by the owner on 2026-12-16** (skill names and enum codes: Claude's proposal, open to renaming before V5).
