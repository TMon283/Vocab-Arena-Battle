// Character sprite sheets (Character GDD v2.0 §9.0, SAD FR-CHAR-007/008).
// Server events carry only stable character codes; the file is looked up here, never taken from a message.
export type SpriteState = "idle" | "basic" | "ultimate" | "stun" | "hit";

/** One horizontal strip: `frames` frames of equal width, played at `fps`. */
export interface SpriteSheet {
  src: string;
  frames: number;
  fps: number;
}

export type SpriteManifest = Record<string, Partial<Record<SpriteState, SpriteSheet>>>;

// Empty until the Blender renders exist: every lookup falls back to the generic effect in Sprite.tsx.
// Example entry: akira: { idle: { src: "/characters/akira/akira_idle.webp", frames: 8, fps: 12 } }
export const SPRITES: SpriteManifest = {};

/** The sheet for a state; a missing state uses the character's idle sheet (Character GDD §6.2). */
export function resolveSprite(manifest: SpriteManifest, code: string, state: SpriteState) {
  if (!Object.hasOwn(manifest, code)) return undefined; // unknown code, including "__proto__"
  return manifest[code][state] ?? manifest[code].idle;
}
