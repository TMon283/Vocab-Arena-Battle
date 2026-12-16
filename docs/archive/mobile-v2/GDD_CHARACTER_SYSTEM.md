# VOCAB ARENA — GAME DESIGN DOCUMENT
# CHARACTER SYSTEM v2.2 — MOBILE APP

| Metadata | Value |
|---|---|
| Document ID | VA-GDD-CHAR-002 |
| Version | 2.2 |
| Status | Proposed mobile baseline |
| Product | Vocab Arena |
| Client | Flutter |
| Battle renderer | Flame 2D |
| Backend | Spring Boot |
| Target users | Ages 10–18 |
| Roster source | Original Character System v1.0 only |
| Related documents | `GDD_BATTLE_SYSTEM.md`, `SYSTEM_SPECIFICATION_MOBILE_v2.0.md` |

> **Character-source lock:** This GDD carries forward the original four characters from Character System v1.0: Akira, Yuna, Ren and Sora. Do not use Anime Crossover Character System v1.1. Do not add third-party anime characters, names, costumes, signature moves, logos, music or assets without appropriate rights. The character concepts in this document are original Vocab Arena IP candidates and must still pass name/art review before production release.

---

# 1. Character System Overview

## 1.1 Purpose

Character System provides the visual identity and battle presentation layer for Vocab Arena. It owns:
- Character catalog and selectable character metadata.
- Character select and lock-in experience for authenticated multiplayer users.
- Basic and Ultimate skill definitions.
- Animation, VFX and SFX manifests.
- Flame character entities and battle-lane presentation.
- Character state machine and asset lifecycle.
- Local cosmetic/profile presentation if approved in later versions.

Character System does not own correctness, score, timer, stun authority, team score or match results. Those belong to the server-side Battle Domain.

## 1.2 Integration with the mobile product

| Product mode | Character behavior |
|---|---|
| Guest Solo Practice | No character select; no character battle scene |
| Registered Solo Practice | Character is not required; practice remains a learning flow |
| Flashcard Learning | No character required; cards focus on vocabulary |
| Private 1v1 | Both registered/eligible players select one character before match |
| Private 2v2 | All four registered/eligible players select one character before match |
| Teacher/Admin Portal | No learner character system |

Character presentation is available only in multiplayer battle in the initial release. Guest users cannot select, unlock or use a battle character.

## 1.3 Design pillars

### Pillar A — Distinct Identity

Each character must have a unique silhouette, palette, pose language, animation timing, VFX shape and SFX identity. Character identity must remain recognizable on a small mobile screen.

### Pillar B — Equal Competitive Power

All characters are mechanically equal:
- Same Basic trigger.
- Same Ultimate trigger.
- Same stun rules.
- No extra correct answers.
- No answer-time bonus.
- No timer reduction or extension.
- No stun resistance.
- No score multiplier.
- No win-rate advantage from rarity or ownership.

### Pillar C — Mobile Readability

- Character and effect remain readable on phone displays.
- Question/answers retain visual priority.
- VFX must not cover answer controls, timer or team score.
- 2v2 shows four characters without shrinking the question to unusable size.
- Effects adapt to device performance and Reduced Motion.

### Pillar D — Safe for Young Players

- Anime/fantasy style without gore or graphic injury.
- Age-appropriate clothing and character depiction.
- No sexualized presentation.
- No humiliating defeat pose or insulting emote.
- No intense flashing or high-frequency screen shake.
- No paid random character rewards in the initial release.

### Pillar E — Reusable, Data-Driven Content

A new character should be added primarily through validated catalog data and assets, not new Battle Domain code. Server events use stable character/skill IDs; Flame uses local whitelisted manifests.

---

# 2. Scope and Availability

## 2.1 MVP roster

The original four character concepts remain:

1. Akira — Dark Flame Knight (Fire), male.
2. Yuna — Moon Witch (Moon), female. Changed from Frost Mage (Ice) in v2.2 by ADR-MOB-019.
3. Ren — Shadow Assassin (Shadow), male.
4. Sora — Light Mage (Light), female.

v2.1 art direction (ADR-MOB-016): the two female characters follow a magic theme; the two male characters follow a dark, phantom, "cool" theme. IDs, elements and skills are unchanged, except Yuna's element and skills (v2.2, ADR-MOB-019); archetype is presentation-only. Dark styling stays age-appropriate: no gore, horror imagery or frightening jump effects.

All four should be available to eligible registered multiplayer users in MVP to avoid pay-to-win or character availability imbalance. If a staged prototype starts with two characters, it must use two from this original roster and must not make the other two stronger or exclusive.

## 2.2 Prototype stages

| Stage | Scope |
|---|---|
| Technical prototype | Two original characters, all required battle states, one Basic and one Ultimate each |
| Mobile MVP | Four original characters, character selection, mirrored selection allowed, mobile Flame presentation |
| Post-MVP | Cosmetic variants, more original characters, profile showcase and additional victory presentation |

The pipeline must work with two characters before art production expands to all four.

## 2.3 Character access rules

- Guest: cannot access Character Select or multiplayer.
- Registered/eligible user: may select any character marked playable.
- All MVP characters are unlocked by default.
- Mirror match is allowed: multiple/all players may choose the same character.
- Character ID is locked when the match starts.
- Disconnect/reconnect preserves the selected character snapshot.
- No character stats or rarity appear in MVP.

---

# 3. Character Data Model

## 3.1 Identity fields

| Field | Type | Description |
|---|---|---|
| `characterId` | String | Stable ID: `akira`, `yuna`, `ren`, `sora` |
| `displayName` | String | Display name |
| `title` | String | Character title |
| `element` | Enum | `FIRE`, `MOON`, `WIND`, `LIGHT` |
| `archetype` | Enum | Visual/combat identity label only |
| `shortBio` | String | Short introduction |
| `lore` | String | Optional character story |
| `releaseVersion` | String | Catalog version |
| `isPlayable` | Boolean | Whether character can be selected |
| `sortOrder` | Integer | Selection order |
| `contentRating` | String/Enum | Internal age-appropriateness review state |

`element` and `archetype` are visual/lore classifications only. They do not create elemental counters, damage bonuses or gameplay advantages.

## 3.2 Asset fields

| Field | Type | Description |
|---|---|---|
| `portraitAssetKey` | String | Small avatar/portrait |
| `selectArtworkKey` | String | Character selection artwork |
| `battleAtlasKey` | String | Sprite atlas or skeletal asset reference |
| `animationManifestKey` | String | Animation mappings |
| `vfxManifestKey` | String | VFX mappings |
| `sfxManifestKey` | String | Audio mappings |
| `victoryArtworkKey` | String | Optional result screen art |
| `assetVersion` | String | Immutable asset manifest version |
| `fallbackCharacterKey` | String | Approved fallback presentation |

The server sends stable IDs and approved keys, never arbitrary paths or executable asset URLs. The mobile app resolves keys against a locally shipped/validated manifest or an approved signed remote manifest.

## 3.3 Skill model

Each MVP character has exactly two skills:

- `BASIC`: one attack presentation for an accepted correct answer unless that answer triggers Ultimate.
- `ULTIMATE`: one presentation when that individual player reaches three consecutive correct answers.

| Field | Type | Description |
|---|---|---|
| `skillId` | String | Stable skill code |
| `characterId` | String | Owning character |
| `skillType` | Enum | `BASIC`, `ULTIMATE` |
| `displayName` | String | Display label |
| `triggerType` | Enum | `CORRECT_ANSWER`, `THREE_CORRECT_STREAK` |
| `animationKey` | String | Flame animation mapping |
| `vfxKey` | String | Flame VFX mapping |
| `sfxKey` | String | Audio mapping |
| `durationMs` | Integer | Presentation duration target |
| `cameraProfile` | String | Optional approved camera preset |
| `priority` | Enum | Presentation priority |

Do not add damage, attack power, critical chance, cooldown reduction, accuracy bonuses or stun resistance fields to the gameplay model.

---

# 4. Original Character Roster

All descriptions below continue the original Character System v1.0 design. v2.1 updates only visual direction (ADR-MOB-016); triggers, skills and IDs are unchanged.

## 4.1 Akira — Dark Flame Knight

- **Element:** FIRE.
- **Gender / theme:** male; dark knight.
- **Combat identity:** decisive armored knight wielding black flame, heavy and direct movement.
- **Visual direction:** black, deep purple and ember red; dark armor with a clear sword silhouette; black/purple flame trails with ember-red edges.

### Basic — Blazing Slash

- Trigger: correct answer that does not trigger Ultimate.
- Animation: lower stance, sword draw, short forward movement and horizontal slash.
- VFX: curved black/purple flame trail, ember particles and compact impact burst.
- SFX: sword draw, clean slash and flame accent.
- Duration target: 650–900 ms.

### Ultimate — Phoenix Burst

- Trigger: third consecutive correct answer by Akira's player.
- Animation: raise sword, gather flame into a phoenix silhouette, release a finishing slash.
- VFX: dark-flame phoenix silhouette (purple core, ember edges), flame trail and controlled impact burst.
- SFX: short energy build, phoenix call and impact.
- Duration target: 1,400–1,900 ms.
- Camera: optional subtle zoom; question UI must remain fully usable.

### Victory signature

Akira plants the sword; a small black-flame ring circles the blade and dissolves into embers.

## 4.2 Yuna — Moon Witch

- **Element:** MOON (changed from ICE in v2.2, ADR-MOB-019).
- **Gender / theme:** female; magic (witch).
- **Combat identity:** calm and graceful witch who shapes moonlight into crescents.
- **Visual direction:** lavender hair; black witch outfit (wide-brim hat, corset, detached sleeves, cape) with burgundy accents and violet gems. Moonlight VFX in pale lavender and silver-white, kept lighter than Akira's black/purple flame: crescents, moon sigil, soft glow. No staff.
- **Age-appropriate outfit (Pillar D):** neckline raised to the collarbone, no garter straps.

### Basic — Crescent Bolt

- Skill ID: `crescent_bolt`.
- Trigger: correct answer that does not trigger Ultimate.
- Animation: raise a hand, draw a crescent of moonlight and launch it.
- VFX: lavender crescent projectile, silver trail and small moon-shard impact.
- SFX: soft chime, launch whoosh and light impact.
- Duration target: 650–900 ms.

### Ultimate — Lunar Eclipse

- Skill ID: `lunar_eclipse`.
- Trigger: third consecutive correct answer by Yuna's player.
- Animation: lift both hands; a full-moon sigil forms behind her, a shadow crosses it into a crescent, then a wave of crescent shards is released.
- VFX: moon sigil with an eclipse ring, crescent shards and a soft silver burst.
- SFX: rising chime tone and a gentle resonant impact.
- Duration target: 1,400–1,900 ms.

### Victory signature

Yuna tips her hat; a small crescent moon appears behind her and fades into lavender sparkles.

## 4.3 Ren — Shadow Wind Assassin

- **Element:** WIND.
- **Gender / theme:** male; phantom assassin.
- **Combat identity:** silent, agile assassin moving like a shadow on the wind.
- **Visual direction:** charcoal, dark teal and pale jade; hooded silhouette with twin short blades; translucent shadow-wind ribbons, afterimages and speed lines.

### Basic — Gale Dash

- Trigger: correct answer that does not trigger Ultimate.
- Animation: short dash and a clean wind slash.
- VFX: shadow-wind arc, afterimage and speed lines.
- SFX: air sweep and light slash.
- Duration target: 600–850 ms.

### Ultimate — Tempest Spiral

- Trigger: third consecutive correct answer by Ren's player.
- Animation: spin, form a compact vortex and release a wind surge.
- VFX: dark spiral vortex, multiple shadow-wind trails and impact ring.
- SFX: rising wind followed by a clear impact.
- Duration target: 1,400–1,900 ms.

### Victory signature

Ren steps out of a fading afterimage; a shadow-wind ribbon wraps around and dissolves.

## 4.4 Sora — Light Mage

- **Element:** LIGHT.
- **Gender / theme:** female; magic.
- **Combat identity:** calm and precise light mage.
- **Visual direction:** pale gold, white and sky blue; rays, circles and small luminous particles.

### Basic — Lumen Shot

- Trigger: correct answer that does not trigger Ultimate.
- Animation: extend hand/weapon and project a clean light projectile.
- VFX: controlled light projectile, subtle glow and sparkle impact.
- SFX: short clear luminous tone.
- Duration target: 650–900 ms.

### Ultimate — Stellar Nova

- Trigger: third consecutive correct answer by Sora's player.
- Animation: form a sigil, summon points of light and release a star-shaped energy burst.
- VFX: star sigil, radial rays and controlled bloom.
- SFX: short energy build and luminous burst.
- Duration target: 1,400–1,900 ms.

### Victory signature

Sora raises a hand; a small star ring forms behind the character and fades into light.

---

# 5. Skill Trigger Integration — 1v1 and 2v2

## 5.1 Individual streak ownership

Every player owns an independent `correctStreak`, regardless of mode.

- In 1v1, there are two independent streak counters.
- In 2v2, there are four independent streak counters.
- Teammates do not share a streak.
- One teammate's correct answers cannot trigger the other's Ultimate.
- Wrong/timeout resets only the affected player's streak.

## 5.2 Basic trigger

When the server confirms a correct answer:
1. Update that player's correct count.
2. Update that player's streak.
3. If streak is 1 or 2, emit that character's Basic event.
4. If the streak is 3, emit Ultimate instead and reset that player's streak.
5. The client resolves the character/skill to a local Flame manifest.

## 5.3 Ultimate trigger

At the third consecutive correct answer:
- Add one correct answer.
- Emit one Ultimate event.
- Do not emit Basic for that answer.
- Reset that player's streak to zero after the event is committed.
- Begin the next streak with the next correct answer.

This applies to each player individually in both 1v1 and 2v2.

## 5.4 Wrong/timeout

- Emit a stun presentation event for the player who answered incorrectly/timed out.
- Server applies the three-second input lock.
- Reset only that player's streak.
- Do not trigger attack.
- Teammates/opponents continue independently.

## 5.5 Hit reaction

Distinguish:
- `STUN`: penalty caused by own wrong/timeout; may include a temporary input lock.
- `HIT_REACT`: visual reaction caused by an opponent's attack presentation; never locks input or changes timer/score.

In 2v2, attack target selection is a presentation-only policy. It cannot affect the target's question flow or result.

---

# 6. Character Selection System

## 6.1 Eligibility

- Character selection is available only in authenticated, eligible multiplayer rooms.
- Guest Solo Practice does not display character selection.
- Flashcard mode does not require a character.
- The player must be room member before requesting the character catalog for that match.
- Server validates `characterId` and `isPlayable`.

## 6.2 1v1 flow

1. Two users join the private room.
2. Host locks match configuration.
3. Both enter Character Select.
4. Each previews character portrait, title, element and Basic/Ultimate presentation.
5. Each selects and locks one character.
6. Server snapshots both character IDs.
7. Both ready; countdown begins.

## 6.3 2v2 flow

1. Four users join the private room.
2. Team slots are assigned according to the approved team policy.
3. All four enter Character Select.
4. Each selects and locks one character independently.
5. Mirror picks are allowed across or within teams.
6. Server snapshots all four character IDs and team membership.
7. Battle begins only when all four are ready.

## 6.4 Character Select screen content

- Portrait and select artwork.
- Display name and title.
- Element/archetype label as flavor only.
- Short bio.
- Preview Basic.
- Preview Ultimate.
- Player's selected/locked state.
- Lock In button.
- Team indicator in 2v2.

Do not show combat stats, damage, attack speed, defense or rarity.

## 6.5 Mobile interaction behavior

- Swipe or horizontal carousel may browse the roster.
- A tap selects a card; a distinct Lock In action confirms.
- Preview animations must be optional and may be muted.
- Selection must remain usable at small screen widths.
- When four players are selecting in 2v2, show readiness separately from selected character.
- App resume must restore the server's selected/locked state.
- Character selection must not require a network-loaded high-resolution preview to function; use cached thumbnails/fallbacks.

---

# 7. Animation State Machine — Mobile/Flame

## 7.1 Character animation states

| State | Purpose | Trigger |
|---|---|---|
| `IDLE` | Default waiting loop | Default |
| `INTRO` | Character entrance | `BATTLE_STARTED` |
| `BASIC_ATTACK` | Basic skill presentation | `BASIC_ATTACK_EVENT` |
| `ULTIMATE` | Ultimate presentation | `ULTIMATE_ATTACK_EVENT` |
| `STUN` | Own wrong/timeout penalty | `PLAYER_STUN_STARTED` |
| `HIT_REACT` | Visual reaction to enemy attack | Attack impact presentation |
| `VICTORY` | Character win pose | Winning result |
| `DEFEAT` | Character loss presentation | Losing result |
| `DRAW` | Neutral draw presentation | Draw result |

`INTRO` must finish or be skipped before the first question is visually introduced, but it must not delay the server start or consume answer time. If device performance is low, the renderer may skip intro.

## 7.2 State priority

Recommended presentation priority:
1. `VICTORY`, `DEFEAT`, `DRAW`.
2. `ULTIMATE`.
3. `STUN`.
4. `BASIC_ATTACK`.
5. `HIT_REACT` (can use a separate overlay layer).
6. `IDLE`.

`HIT_REACT` is allowed to overlay an attack only if the rig/atlas supports it safely. A hit reaction must never override the server's stun state.

## 7.3 Separate gameplay and presentation state

- Server battle state is authoritative.
- Flutter question state is driven by server snapshots/events.
- Flame animation state is local presentation.
- Animation finish callbacks must never open questions, release stun or calculate score.
- If animation is late, skip or shorten it.
- If an Ultimate arrives while Basic is playing, Ultimate may replace the Basic presentation.
- Incoming attacks may be queued/coalesced with a bounded policy, but every logical result remains in server state even if an effect is skipped.
- On result, stop non-terminal animation queue and play the correct result pose.

## 7.4 Flutter–Flame integration boundary

Flutter owns:
- App lifecycle, navigation and room state.
- Question card, four answer buttons and timer.
- Team/player progress UI.
- Accessibility semantics, text scale, reduced motion and audio settings.
- Network/reconnect indicators.

Flame owns:
- Arena scene and character placement.
- Character component/entity instances.
- Idle/attack/stun/result animation playback.
- VFX, particles and non-authoritative impact presentation.
- Camera effects that comply with accessibility settings.
- Asset preload and dispose lifecycle.

Do not place answer correctness or scoring logic inside Flame components.

---

# 8. 1v1 and 2v2 Arena Presentation

## 8.1 1v1

- Two character lanes on opposite sides.
- Clear opponent/local player identity.
- Attack animation travels toward the opponent lane.
- Opponent hit reaction is cosmetic only.
- Both players may be on different question indexes; arena events must identify the originating player and question index.
- Do not force camera focus to follow the fastest player if it makes the local question unreadable.

## 8.2 2v2

- Four character lanes in two opposing team groups.
- Team color/shape treatment must be distinct and accessible without relying on color alone.
- Each player has a stable lane/position during the match.
- Each character's attacks must be attributable to the player who answered correctly.
- Target selection among opposing characters requires a separate approved cosmetic policy.
- A completed player may remain visually present while teammates continue.
- No character is removed or defeated based on number of hits.
- The attack presentation must not conceal the local player's answer options.

## 8.3 Target-selection policy — open decision

Recommended implementation for first 2v2 prototype:
- Server emits an optional `presentationTargetPlayerId`.
- Default candidate: deterministic round-robin among the two opponents, derived from an authoritative team attack sequence.
- If no target is specified, client plays an attack into the opposing team area without assigning a specific target.
- Target never changes target player's gameplay state.

This policy is not yet owner-approved.

---

# 9. Animation and VFX Asset Pipeline

## 9.1 Per-character asset checklist

| Asset | Prototype | Mobile MVP |
|---|---:|---:|
| Portrait | Required | Required |
| Selection artwork | Required | Required |
| Battle atlas/skeletal asset | Required | Required |
| Idle | Required | Required |
| Intro | Shared/optional | Required or approved shared variant |
| Basic Attack | Required | Required |
| Ultimate | Required | Required |
| Stun | Required | Required |
| Hit Reaction | Required | Required |
| Victory | Required | Required |
| Defeat | Required | Required |
| Draw | Shared acceptable | Shared or character variant |
| Basic VFX | Required | Required |
| Ultimate VFX | Required | Required |
| Stun VFX | Required | Required |
| SFX | Minimal | Complete core set |

## 9.2 Suggested asset directory

```text
mobile/assets/characters/
  akira/
    portrait/
    select/
    atlas/
    animation/
    vfx/
    sfx/
    manifest.json
  yuna/
    portrait/
    select/
    atlas/
    animation/
    vfx/
    sfx/
    manifest.json
  ren/
    portrait/
    select/
    atlas/
    animation/
    vfx/
    sfx/
    manifest.json
  sora/
    portrait/
    select/
    atlas/
    animation/
    vfx/
    sfx/
    manifest.json
```

## 9.3 Naming convention

```text
akira_idle
akira_intro
akira_basic_attack
akira_ultimate
akira_stun
akira_hit_react
akira_victory
akira_defeat

fire_slash
phoenix_burst
akira_stun_effect

akira_attack_sfx
akira_ultimate_sfx
akira_stun_sfx
akira_victory_sfx
```

Stable IDs should be lower_snake_case or another repository-approved convention, but must not change casually after the asset manifests are published.

## 9.4 Manifest example

```json
{
  "schemaVersion": "1.0",
  "characterId": "akira",
  "assetVersion": "1.0.0",
  "renderer": "flame",
  "assets": {
    "portrait": "characters/akira/portrait/akira_portrait.webp",
    "selectArtwork": "characters/akira/select/akira_select.webp",
    "battleAtlas": "characters/akira/atlas/akira_battle_atlas",
    "animations": {
      "IDLE": "akira_idle",
      "INTRO": "akira_intro",
      "BASIC_ATTACK": "akira_basic_attack",
      "ULTIMATE": "akira_ultimate",
      "STUN": "akira_stun",
      "HIT_REACT": "akira_hit_react",
      "VICTORY": "akira_victory",
      "DEFEAT": "akira_defeat"
    },
    "vfx": {
      "BASIC": "fire_slash",
      "ULTIMATE": "phoenix_burst",
      "STUN": "akira_stun_effect"
    },
    "sfx": {
      "BASIC": "akira_attack_sfx",
      "ULTIMATE": "akira_ultimate_sfx",
      "STUN": "akira_stun_sfx",
      "VICTORY": "akira_victory_sfx"
    }
  }
}
```

Asset keys in server events must map to this allowlisted manifest. Do not allow an untrusted server payload to cause arbitrary file/network loading.

## 9.5 Performance targets

- Target smooth 60 FPS on supported mid-range devices.
- Have a graceful fallback that remains usable at 30 FPS on the minimum supported device.
- Use atlases and optimized image dimensions.
- Preload only the selected characters and shared arena assets for the active match.
- Dispose scene resources, listeners, timers and audio handles after leaving battle.
- Pool repetitive particle effects.
- Cap particle count and effect lifetime.
- Use lower-cost effect variants when device performance is degraded.
- Reduced Motion must reduce screen shake, zoom, flashes and particle density.
- A failed VFX/SFX asset must not crash the battle or block question flow.

---

# 10. Character Backend and Data Contracts

## 10.1 Backend responsibilities

- Return the playable character catalog for eligible multiplayer users.
- Validate selected character ID.
- Snapshot each player's character at match start.
- Map character and skill IDs to approved presentation keys.
- Emit attack/stun/result events.
- Enforce exactly one attack event for each accepted correct answer.
- Enforce no attack for wrong/timeout.
- Do not accept client-selected animation/VFX/SFX path strings.
- Preserve selected character on reconnect.

## 10.2 Client responsibilities

- Resolve stable character/skill keys against the local manifest.
- Render the correct Flame components.
- Handle missing assets with fallback.
- Deduplicate event IDs and respect event sequence.
- Keep animation state separate from question state.
- Apply audio and Reduced Motion preferences.
- Never modify server score/result.

## 10.3 Event payload examples

### Basic Attack

```json
{
  "eventId": "uuid",
  "eventType": "BASIC_ATTACK_EVENT",
  "matchId": "uuid",
  "sequence": 42,
  "serverTimestamp": "2026-12-10T10:00:00Z",
  "payload": {
    "playerId": "player-1",
    "teamId": "team-a",
    "characterId": "akira",
    "skillId": "blazing_slash",
    "questionIndex": 4,
    "presentationTargetPlayerId": "player-2"
  }
}
```

### Ultimate

```json
{
  "eventId": "uuid",
  "eventType": "ULTIMATE_ATTACK_EVENT",
  "matchId": "uuid",
  "sequence": 43,
  "serverTimestamp": "2026-12-10T10:00:02Z",
  "payload": {
    "playerId": "player-1",
    "teamId": "team-a",
    "characterId": "akira",
    "skillId": "phoenix_burst",
    "questionIndex": 6,
    "comboThreshold": 3,
    "presentationTargetPlayerId": "player-4"
  }
}
```

The presentation target is optional and cosmetic. It must not trigger gameplay state changes.

### Stun

```json
{
  "eventId": "uuid",
  "eventType": "PLAYER_STUN_STARTED",
  "matchId": "uuid",
  "sequence": 44,
  "serverTimestamp": "2026-12-10T10:00:04Z",
  "payload": {
    "playerId": "player-1",
    "characterId": "akira",
    "stunDurationMs": 3000,
    "stunEndsAt": "2026-12-10T10:00:07Z"
  }
}
```

## 10.4 Event reliability

- Use unique event IDs and monotonic sequence numbers.
- Client ignores duplicate presentation event IDs.
- On sequence gap, request authoritative snapshot.
- Do not replay stale attack event as a new gameplay action after reconnect.
- Reconnect snapshot includes current player/team/character and animation-safe state.
- If asset missing, play a neutral fallback effect; do not fabricate score or skill trigger.

---

# 11. Data Model

## 11.1 `characters`

| Column | Description |
|---|---|
| `id` | Internal primary key |
| `character_code` | Unique stable code |
| `display_name` | Display name |
| `title` | Character title |
| `element` | Visual element |
| `archetype` | Visual archetype |
| `short_bio` | Short introduction |
| `portrait_asset_key` | Portrait manifest key |
| `select_asset_key` | Select artwork manifest key |
| `animation_manifest_key` | Animation manifest key |
| `vfx_manifest_key` | VFX manifest key |
| `sfx_manifest_key` | SFX manifest key |
| `asset_version` | Manifest version |
| `is_playable` | Playable flag |
| `sort_order` | Display order |
| `created_at`, `updated_at` | Timestamps |

## 11.2 `character_skills`

| Column | Description |
|---|---|
| `id` | Internal key |
| `character_id` | FK to character |
| `skill_code` | Stable skill key |
| `display_name` | Display name |
| `skill_type` | BASIC/ULTIMATE |
| `trigger_type` | CORRECT_ANSWER/THREE_CORRECT_STREAK |
| `animation_key` | Manifest key |
| `vfx_key` | Manifest key |
| `sfx_key` | Manifest key |
| `duration_ms` | Presentation target |
| `is_active` | Active flag |

## 11.3 Match character snapshot

At minimum `match_players` stores:
- `match_id`
- `player_id`
- `team_id` nullable for 1v1
- `character_id`
- `character_display_snapshot`
- `asset_manifest_version`
- `locked_at`

The match must remain visually reproducible if the catalog is updated later.

`user_characters` is not required in MVP if all four original characters are unlocked by default. Do not introduce an unlock/economy system until a separate approved design exists.

---

# 12. Safety, Moderation and Licensing

- Use original Vocab Arena characters only.
- Do not use the Anime Crossover v1.1 roster for implementation.
- Review character art, poses, costume and VFX for suitability for ages 10–18.
- Avoid graphic injury, blood, gore, sexualization and humiliating defeat.
- No free-form text or voice chat in character selection/battle MVP.
- Character identity/cosmetics never create competitive advantage.
- No paid random reward/gacha for children in the initial product.
- Ensure character assets have recorded creator/source/license metadata.
- Do not package unlicensed third-party music, fonts or artwork.
- Keep asset provenance with the project.

---

# 13. Acceptance Criteria

1. Character catalog includes Akira, Yuna, Ren and Sora from original Character System v1.0.
2. Guest mode cannot access Character Select.
3. Authenticated eligible players can select/lock one playable character in 1v1.
4. All four players can select/lock a character in 2v2.
5. Mirror matches are allowed.
6. Server snapshots each selected character at match start.
7. Every correct answer produces exactly one Basic or Ultimate event for the answering player.
8. Third consecutive correct answer triggers Ultimate instead of Basic.
9. Each player's streak is independent in 2v2.
10. Wrong/timeout triggers the appropriate player's Stun presentation.
11. Opponent hit reaction never locks input.
12. Flame renders event-driven animation without changing battle state.
13. Character assets load by allowlisted manifest keys.
14. Missing asset has a fallback and does not crash or block the battle.
15. Animation does not obscure answer controls or question timer.
16. Reduced Motion and mute settings work.
17. Reconnect does not duplicate skill presentation or alter score.
18. No character provides a gameplay advantage.
19. Both 1v1 and 2v2 layouts remain readable on supported mobile devices.
20. Result pose reflects the server's final result, not a client-side guess.

---

# 14. Production Plan

## Stage 1 — Mobile character proof of concept
- Create Flame battle scene with one arena.
- Integrate two original characters (recommended: Akira and Yuna for distinct knight/witch silhouettes).
- Implement local mock events for Idle, Basic, Ultimate, Stun and Hit Reaction.
- Verify portrait/selection artwork and mobile safe areas.
- Verify Flame scene lifecycle and cleanup.

## Stage 2 — Server integration
- Add Character Catalog API.
- Implement character selection/lock-in.
- Snapshot selected character in match.
- Connect Basic/Ultimate/Stun events.
- Test duplicate/reordered events and reconnect.

## Stage 3 — 1v1 polish
- Complete 1v1 arena positions.
- Add victory/defeat/draw states.
- Add audio/reduced motion.
- Profile performance on target devices.

## Stage 4 — 2v2 presentation
- Add four character lanes.
- Display team groupings and per-player progress.
- Add cosmetic attack-target behavior after owner decision.
- Test four simultaneous progress streams and animation bursts.

## Stage 5 — Full original roster
- Add Ren and Sora.
- Validate consistent asset naming/manifests.
- Complete QA and accessibility review.

Do not produce all four full animation sets before the first two-character Flame pipeline is validated.

---

# 15. Open Decisions

| ID | Decision | Status |
|---|---|---|
| CHAR-ADR-01 | Sprite sheet vs skeletal animation/Spine pipeline | Resolved: Blender-rendered sprite sheets packed into atlases (ADR-MOB-016) |
| CHAR-ADR-02 | Portrait vs landscape vs adaptive battle orientation | Resolved: portrait everywhere (ADR-MOB-014) |
| CHAR-ADR-03 | Final mobile character canvas, atlas and texture budgets | Open |
| CHAR-ADR-04 | 2v2 attack target selection | Resolved: round-robin, cosmetic only (ADR-MOB-005) |
| CHAR-ADR-05 | Whether preview animation is preloaded or downloaded on demand | Open |
| CHAR-ADR-06 | Audio mix and haptic feedback policy | Open |
| CHAR-ADR-07 | Asset delivery local bundle vs remote CDN/versioned packs | Open |

Recommended prototype defaults:
- 2D anime art.
- Side-view arena.
- Flame sprite/animation components.
- Subtle camera zoom for Ultimate only.
- Portrait character selection screen.
- Prototype both battle orientations; evaluate landscape for 2v2.
- All four characters unlocked for MVP.

---

# 16. Version History

| Version | Change |
|---|---|
| 1.0 | Original platform-neutral character design: Akira, Yuna, Ren, Sora; Basic/Ultimate; animation states; character selection; asset pipeline; backend/client separation. |
| 2.0 | Rewritten for Flutter + Flame mobile app; adds Guest restrictions, authenticated multiplayer selection, 2v2 four-character presentation, independent player skill streaks, mobile asset lifecycle, orientation/accessibility and event contracts. |
| 2.1 | Art direction per ADR-MOB-016: Akira → dark flame knight (male), Ren → shadow wind assassin (male), Yuna and Sora → female mages; Blender → sprite-sheet pipeline; CHAR-ADR-01/02/04 resolved. No rule, ID or skill change. |
| 2.2 | ADR-MOB-019: Yuna becomes Moon Witch (element ICE → MOON; skills Crescent Bolt / Lunar Eclipse); element enum `FIRE`, `MOON`, `WIND`, `LIGHT`; age-appropriate outfit note. `characterId` and rules unchanged. |

**End of GDD — Character System v2.2.**
