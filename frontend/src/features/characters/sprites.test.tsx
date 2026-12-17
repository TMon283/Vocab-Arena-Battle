import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import Sprite from "./Sprite";
import { resolveSprite, type SpriteManifest } from "./sprites";

const idle = { src: "/characters/akira/akira_idle.webp", frames: 8, fps: 12 };
const basic = { src: "/characters/akira/akira_basic.webp", frames: 10, fps: 12 };
const MANIFEST: SpriteManifest = { akira: { idle, basic } };

describe("sprite whitelist", () => {
  it("uses the sheet for the state, or the character's idle sheet", () => {
    expect(resolveSprite(MANIFEST, "akira", "basic")).toBe(basic);
    expect(resolveSprite(MANIFEST, "akira", "stun")).toBe(idle);
  });

  it("never resolves an unknown code", () => {
    expect(resolveSprite(MANIFEST, "goku", "idle")).toBeUndefined();
    expect(resolveSprite(MANIFEST, "__proto__", "idle")).toBeUndefined();
  });

  it("plays a known sheet and falls back to the element effect otherwise", () => {
    render(<Sprite code="akira" state="basic" label="Bạn: Akira" manifest={MANIFEST} />);
    expect(screen.getByRole("img", { name: "Bạn: Akira" }).getAttribute("style")).toContain(
      "akira_basic.webp",
    );
    render(
      <Sprite code="sora" element="VIOLET" state="hit" label="Đối thủ: Sora" manifest={MANIFEST} />,
    );
    expect(screen.getByRole("img", { name: "Đối thủ: Sora" }).textContent).toBe("🦋");
  });
});
