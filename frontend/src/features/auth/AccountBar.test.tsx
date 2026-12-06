import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import AccountBar from "./AccountBar";
import { fakeBackend, ME } from "./testing";

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

describe("Account bar", () => {
  it("invites guests to sign in", async () => {
    fakeBackend({ "GET /api/v1/me": () => [401, { error: "x" }] });
    render(<AccountBar />);

    expect((await screen.findByRole("link", { name: "Đăng nhập" })).getAttribute("href")).toBe(
      "/login",
    );
  });

  it("greets a signed-in player and signs them out", async () => {
    const calls = fakeBackend({
      "GET /api/v1/me": () => [200, ME],
      "POST /api/v1/auth/logout": () => [204],
    });
    render(<AccountBar />);

    expect(await screen.findByText("Xin chào, Bé Na")).toBeTruthy();
    fireEvent.click(screen.getByRole("button", { name: "Đăng xuất" }));

    expect(await screen.findByRole("link", { name: "Đăng nhập" })).toBeTruthy();
    expect(calls.find((c) => c.url === "/api/v1/auth/logout")!.headers["X-CSRF-TOKEN"]).toBe("t-1");
  });

  it("asks a Google player without a profile to finish it", async () => {
    fakeBackend({
      "GET /api/v1/me": () => [200, { ...ME, nickname: null, avatarKey: null, needsProfile: true }],
    });
    render(<AccountBar />);

    expect((await screen.findByRole("link", { name: "Hoàn tất hồ sơ" })).getAttribute("href")).toBe(
      "/profile",
    );
  });
});
