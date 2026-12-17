// Character catalog (Character GDD v2.0 §3, §4). Cosmetic only. Contract: docs/api/BATTLE_API.md
import { call } from "@/features/auth/api";

export interface Skill {
  code: string;
  displayName: string;
  type: "BASIC" | "ULTIMATE";
  animationKey: string;
  vfxKey: string;
  sfxKey: string;
  durationMs: number;
}

export interface GameCharacter {
  code: string;
  displayName: string;
  title: string;
  element: "ICE_LIGHTNING" | "ICE" | "FIRE" | "VIOLET";
  shortBio: string;
  skills: Skill[];
}

export const charactersApi = {
  list: () => call<GameCharacter[]>("GET", "/api/v1/characters"),
};

// Placeholder look per element until the character art arrives (M7).
export const ELEMENTS = {
  ICE_LIGHTNING: { icon: "⚡", label: "Băng–Sét", color: "#5fd4ff" },
  ICE: { icon: "❄️", label: "Băng", color: "#4ea8de" },
  FIRE: { icon: "🔥", label: "Lửa", color: "#e4572e" },
  VIOLET: { icon: "🦋", label: "Tím", color: "#a066ff" },
} as const;

export function skillOf(character: GameCharacter | undefined, type: Skill["type"]) {
  return character?.skills.find((s) => s.type === type);
}
