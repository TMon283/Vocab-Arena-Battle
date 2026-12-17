import type { CSSProperties } from "react";
import styles from "@/features/battle/battle.module.css";
import { ELEMENTS, type GameCharacter } from "./api";
import { resolveSprite, SPRITES, type SpriteManifest, type SpriteState } from "./sprites";

/** A character in the arena. Presentation only: it never changes the battle state. */
export default function Sprite({
  code,
  element,
  state,
  label,
  manifest = SPRITES,
}: {
  code: string;
  element?: GameCharacter["element"];
  state: SpriteState;
  label: string;
  manifest?: SpriteManifest;
}) {
  const sheet = resolveSprite(manifest, code, state);
  const loop = state === "idle" || state === "stun";
  if (sheet) {
    const style = {
      "--src": `url("${sheet.src}")`,
      "--frames": sheet.frames,
      "--duration": `${sheet.frames / sheet.fps}s`,
      "--iterations": loop ? "infinite" : 1,
    } as CSSProperties;
    return (
      <div
        role="img"
        aria-label={label}
        className={`${styles.sprite} ${styles[state]}`}
        style={style}
      />
    );
  }
  const look = element ? ELEMENTS[element] : { icon: "⚔️", color: "#8e97c9" };
  return (
    <div
      role="img"
      aria-label={label}
      className={`${styles.fallback} ${styles[state]}`}
      style={{ "--element": look.color } as CSSProperties}
    >
      {look.icon}
    </div>
  );
}
