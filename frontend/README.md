# Vocab Arena — frontend

Next.js 16 (App Router) + TypeScript (strict) + CSS Modules. Dependencies: [[ADR-017-frontend-dependencies]].

Requires Node.js 22. On Windows PowerShell, use `npm.cmd` if `npm` is blocked by the execution policy.

| Command                               | What it does                                           |
| ------------------------------------- | ------------------------------------------------------ |
| `npm.cmd ci`                          | Install the exact versions from `package-lock.json`    |
| `npm.cmd run dev`                     | Dev server on http://localhost:3000                    |
| `npm.cmd test`                        | Unit/component tests (Vitest + Testing Library, jsdom) |
| `npm.cmd run lint`                    | ESLint (`eslint-config-next`)                          |
| `npm.cmd run format` / `format:check` | Prettier                                               |
| `npm.cmd run build`                   | Production build                                       |

Rules from the SAD that apply here: the quiz UI is DOM/React (Phaser only draws the arena, M7), `lang="vi"`, and reduced motion is respected (`globals.css`).
