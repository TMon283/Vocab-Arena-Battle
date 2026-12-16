# ADR-MOB-017: Practice abandonment, reporting and nickname policies

- **Status:** Accepted
- **Date:** 2026-12-10
- **Decider:** Hoàng Thái Minh (owner)

## Decision

- Practice interruption: session becomes `ABANDONED`; unanswered questions are not recorded; excluded from completion metrics.
- Report path: in-app report form delivered to admins/moderators; reporter identity is never shown to the reported user.
- Nickname: reject values that look like a phone number, email address or URL.

## Consequences

Legal review of child-data handling (ADR-MOB-010) remains open.

## Related QA cases

PRACT-019, OPS-003, SAFE-016, SAFE-021
