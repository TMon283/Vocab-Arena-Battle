---
type: adr
id: ADR-009
status: Accepted
date: 2026-12-06
source: repo/docs/adr/ADR-009-translation-direction.md
---

# ADR-009 — Translation direction per room vs mixed

## Context
Battle GDD v1.0 §1.3 supports English → Vietnamese and Vietnamese → English, and *Mixed* "if the dataset supports it". SAD ADR-009 left the choice open.

## Options
1. **Host picks one direction per room**, `EN_TO_VI` or `VI_TO_EN` (recommended for MVP).
2. Mixed: each of the 15 questions picks a direction at random.
3. Both, with Mixed as a third room option.

## Recommendation
Option 1 for MVP. The room config stores `direction`, and it is frozen when the match starts, like every other match setting. `QuestionGenerator` already supports both directions. Mixed (option 3) can be added after M5 with a small change: pick the direction per question in the generator. It needs no data change, because every word already has both sides.

## Consequences
- Both players always get the same direction, so the comparison stays fair.
- Solo practice uses the same setting.

## Status
**Accepted by the owner on 2026-12-06.**
