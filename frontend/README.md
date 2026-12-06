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

## Running with the backend

`/api/*` is forwarded to the backend at `BACKEND_URL` (default `http://localhost:8080`, see `next.config.ts`). Start the database and the backend first:

```powershell
docker compose --env-file .env -f infra/docker-compose.yml up -d   # from the repository root
cd backend; $env:DB_PASSWORD="<same as .env>"; .\gradlew.bat bootRun
cd ..\frontend; npm.cmd run dev    # http://localhost:3000/practice
```

## Accounts (M4.2, ADR-002)

Pages: `/login`, `/register`, `/profile`. The account bar in the layout shows the signed-in player. Every write fetches a CSRF token first (`src/features/auth/api.ts`).

The **"Đăng nhập nhanh bằng Google"** button is hidden unless `frontend/.env.local` (git-ignored) contains `NEXT_PUBLIC_GOOGLE_SIGN_IN=true`. Turn it on only after the backend Google variables in the root `.env.example` are set.
