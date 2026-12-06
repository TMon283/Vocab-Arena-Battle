---
type: adr
id: ADR-012
status: Accepted
date: 2026-12-06
source: repo/docs/adr/ADR-012-completion-time-end-point.md
---

# ADR-012 — Completion time end point when question 15 is wrong or times out

## Context
GDD Battle v1.0 §6.2 defines `completionTime` as running from server battle start until the server records the player's last answer, *including* stun time. If question 15 is wrong or times out, the 3 s stun happens *after* that moment, so it was unclear whether those 3 s count.

## Options
- **A.** Stop at the moment the server records the result of question 15.
- **B.** Add the final 3 s stun.

## Decision (owner, 2026-12-06): Option A
- `completionTime = recordedAt(question 15) − battleStartedAt`, using server time.
- On a correct, wrong or answered question 15, `recordedAt` is the server time when the answer was accepted. On a timeout it is that question's server deadline.
- If question 15 is wrong or times out, it still scores 0 and resets the streak.
- The 3 s stun animation may still play, but those 3 s are **not** added to completion time. There is no next question, so the stun creates no gameplay wait.
- Stun incurred on questions 1–14 still counts, because it delays opening the next question (unchanged from GDD).

## Consequences
- This clarifies the GDD's wording and does not change any rule. The GDD file itself is unchanged; SAD BR-012 and §2.4 reference this ADR.
- Unit tests required in M2: Q15 correct, Q15 wrong, Q15 timeout, and a tie-break decided by this rule.
