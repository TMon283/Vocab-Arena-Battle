# ADR-MOB-007: Teacher portal technology and authentication

- **Status:** Accepted
- **Date:** 2026-12-10
- **Decider:** Hoàng Thái Minh (owner)

## Decision

Next.js + TypeScript portal using the same Spring Boot identity system as the app (no external auth provider). Authorization is role-based per organization membership (teacher, reviewer/content manager, center owner, platform admin).

## Consequences

Single account store; tenant isolation enforced server-side.

## Related QA cases

PORTAL-*
