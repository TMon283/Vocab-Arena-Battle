---
type: api-contract
project: Vocab Arena
version: v1
date: 2026-12-06
source: repo/docs/api/PRACTICE_API.md
---

# Solo practice API — v1 (M3.7)

Base path: `/api/v1/practice`. The answers are JSON. No login yet; accounts and per-player history come in M4.
The frontend calls these paths on its own origin, and Next.js rewrites them to the backend (`BACKEND_URL`, default `http://localhost:8080`).

Rules (SAD journey A, FR-ROOM-012 applied to practice): the server builds and grades the quiz. **The answer key is never sent before a question is answered.** Practice is untimed and has 10 questions. The first answer to a question is final.

## `GET /options`
The topic × level groups that can be practised (published words ≥ 15, the same bar as the [[ADR-005-vocabulary-source|ADR-005]] quality gate).

```json
[{ "topic": "animals", "level": "A1", "wordCount": 20 }, { "topic": "food", "level": "A2", "wordCount": 24 }]
```

## `POST /sessions` → `201`
Request: `{ "topic": "food", "level": "A1", "direction": "EN_TO_VI" | "VI_TO_EN" }`

```json
{
  "sessionId": "3f1c…",
  "direction": "EN_TO_VI",
  "questions": [
    { "number": 1, "prompt": "apple", "options": [{ "id": "q1-o1", "text": "bánh mì" }, { "id": "q1-o2", "text": "quả táo" }, …] }
  ]
}
```
`400` when a field is missing or invalid, or when the group cannot produce an unambiguous quiz (for example, a DRAFT-only group).

## `POST /sessions/{sessionId}/answers` → `200`
Request: `{ "questionNumber": 1, "optionId": "q1-o2" }`

```json
{ "questionNumber": 1, "selectedOptionId": "q1-o2", "correct": true, "correctOptionId": "q1-o2" }
```
Sending another answer for the same question returns the **first** result unchanged.
`400`: unknown question number or an option that does not belong to the question. `404`: unknown or expired session (sessions expire after 2 h).

Errors use the body `{ "error": "…" }`. The frontend shows its own Vietnamese messages, not these English texts.

## Limits (deliberate for MVP)
- Sessions live in backend memory (at most 10,000, expire after 2 h) and are lost on restart (`PracticeSessionStore`, marked `shortcut:`).
- Mistakes are not yet stored per player; the review list exists only on the result screen. Persisting it needs accounts (M4) and `learning_reviews` (M5).

## Tests
- Backend: `PracticeSessionTest` (7, pure) and `PracticeApiIntegrationTest` (4, HTTP + PostgreSQL, includes "the session payload contains no `correct…` field").
- Frontend: `src/features/practice/PracticeApp.test.tsx` (5).
