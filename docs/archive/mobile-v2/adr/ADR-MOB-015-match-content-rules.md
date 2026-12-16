# ADR-MOB-015: Match content selection and timer

- **Status:** Accepted
- **Date:** 2026-12-10
- **Decider:** Hoàng Thái Minh (owner)

## Decision

- Timer fixed at 12 s per question; no presets.
- If the selected pack has fewer valid questions than required (15/20), the match cannot start.
- If it has more, questions are sampled uniformly without replacement using a per-match seed that is stored with the match snapshot.

## Consequences

Reproducible question sets for debugging and audits.

## Related QA cases

VOC-011, VOC-014
