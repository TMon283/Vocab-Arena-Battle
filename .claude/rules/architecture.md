# Architecture and implementation constraints

- Inspect the repository before choosing frameworks or replacing files.
- Preserve existing stack and conventions unless owner approves migration.
- Keep domain logic independent from REST/WebSocket handlers and renderer.
- Treat the SAD stack as a proposal until verified.
- Use database migrations, typed API contracts and idempotent commands.
- Do not leak future correct answers to clients.
- Do not commit secrets; use environment examples with placeholders.
- Add automated tests for every business rule and concurrency edge case.
