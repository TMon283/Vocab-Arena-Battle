# Gameplay invariants

- Treat `docs/VOCAB_ARENA_GDD_BATTLE_SYSTEM_v1.0.md` as authoritative for battle rules.
- Treat `docs/VOCAB_ARENA_GDD_CHARACTER_SYSTEM_v1.0.md` as authoritative for characters.
- Never use the Anime Crossover v1.1 document for implementation.
- Never add HP/KO victory, damage-based scoring, character stat advantages or paid power.
- The 3rd consecutive correct answer triggers Ultimate instead of Basic; then reset streak to zero.
- Wrong/timeout resets streak and applies a server-enforced 3-second stun.
- A hit reaction from the opponent is visual only.
- Server owns all scores, deadlines, correct answers, stun and match results.
- Ask before changing any invariant.
