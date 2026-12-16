---
type: adr
id: ADR-017
status: Accepted
date: 2026-12-06
source: repo/docs/adr/ADR-017-frontend-dependencies.md
---

# ADR-017 — Frontend dependencies and styling (M1b)

## Context
[[ADR-001-technology-stack|ADR-001]] approved Next.js + TypeScript (and Phaser 3 for the arena). M1b needs a skeleton with lint, formatting, tests and CI. CLAUDE.md requires approval before adding dependencies.

## Decision (owner, 2026-12-06)
| Package | Version | Why |
|---|---|---|
| `next`, `react`, `react-dom` | 16.5.0 / 19.3.1 | App framework (ADR-001), created with `create-next-app@16.5.0` (App Router, `src/`, no Tailwind, no experimental flags) |
| `typescript`, `@types/*` | ^5; `@types/node` ^22 | Strict TypeScript; `@types/node` matches the Node 22 runtime, which Vitest 5 also requires |
| `eslint`, `eslint-config-next` | ^10 / 16.5.0 | Lint |
| `prettier` | ^3.10 | Formatting (`endOfLine: auto`, so Windows CRLF checkouts do not fail) |
| `vitest`, `@vitejs/plugin-react`, `jsdom`, `@testing-library/react`, `@testing-library/dom` | ^5.1 / ^6.3 / ^31 / ^16.3 / ^10.4 | Unit/component tests |

**Styling:** CSS Modules, built into Next.js, so no dependency is added. Game theme variables live in `globals.css`.

**Not added yet:** Phaser. It will be added in M7 (latest is 4.2.1 on 2026-12-06; ADR-001 named Phaser 3, so the major version will be confirmed when M7 starts). *(Superseded 2026-12-16: Phaser will not be added — [[ADR-018-web-v2-scope-and-source-of-truth|ADR-018]], [[ADR-020-roster-and-art-pipeline|ADR-020]].)*

## Alternatives considered
- Jest instead of Vitest: needs more configuration for TypeScript/ESM. Rejected.
- Tailwind CSS: one more dependency. CSS Modules chosen.

## Consequences
- All tools are free and open source. `npm audit --omit=dev` reported 0 vulnerabilities on 2026-12-06.
- Vitest 5 requires Node ^22.12, ^24 or ≥26.
