import { cleanup, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it } from "vitest";
import Home from "./page";

afterEach(cleanup);

describe("Home page", () => {
  it("shows the game name as the main heading", () => {
    render(<Home />);

    expect(screen.getByRole("heading", { level: 1, name: "Vocab Arena" })).toBeTruthy();
  });

  it("explains the game in Vietnamese for the target players", () => {
    render(<Home />);

    expect(screen.getByText(/học từ vựng tiếng Anh/i)).toBeTruthy();
  });

  it("links to solo practice", () => {
    render(<Home />);

    expect(screen.getByRole("link", { name: "Luyện tập một mình" }).getAttribute("href")).toBe(
      "/practice",
    );
  });
});
