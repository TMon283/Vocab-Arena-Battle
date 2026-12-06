// Preset avatars (ADR-002: no uploads). Original placeholders until the art pipeline (M7).
export const AVATARS = [
  { key: "avatar-1", icon: "🔥", color: "#e4572e" },
  { key: "avatar-2", icon: "❄️", color: "#4ea8de" },
  { key: "avatar-3", icon: "🌪️", color: "#2ec27e" },
  { key: "avatar-4", icon: "✨", color: "#ffd166" },
  { key: "avatar-5", icon: "🌙", color: "#9b5de5" },
  { key: "avatar-6", icon: "🌊", color: "#00b4d8" },
  { key: "avatar-7", icon: "⚡", color: "#f15bb5" },
  { key: "avatar-8", icon: "🍀", color: "#80b918" },
] as const;

export function avatarOf(key: string | null) {
  return AVATARS.find((a) => a.key === key) ?? AVATARS[0];
}
