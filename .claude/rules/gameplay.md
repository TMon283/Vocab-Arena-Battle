# Gameplay invariants

- Treat `docs/VOCAB_ARENA_GDD_BATTLE_SYSTEM_v2.0.md` as authoritative for battle rules.
- Treat `docs/VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v2.0.md` as authoritative for characters.
- Never use the Anime Crossover v1.1 document for implementation.
- Never add HP/KO victory, damage-based scoring, character stat advantages or paid power.
- The 3rd consecutive correct answer triggers Ultimate instead of Basic; then reset streak to zero.
- Wrong/timeout resets streak and applies a server-enforced 3-second stun.
- A hit reaction from the opponent is visual only.
- 1v1 = 15 questions; 2v2 = 20 questions **per player** (same set, each answers all 20), team score ≤ 40, tie-break = lower `max` of teammates' completion times, then draw (ADR-019).
- Every player gets the same question set, but their own order of questions and of the 4 options (ADR-022). Ids stay stable so grading is unchanged.
- Streak, Ultimate and stun are per player in both modes; a 2v2 attack target is presentation only.
- Roster v2.0: Akira Ice-Lightning, Yuna Frost, Ren Flame, Sora Violet (ADR-020). No Phaser.
- Server owns all scores, deadlines, correct answers, stun and match results.
- Ask before changing any invariant.
