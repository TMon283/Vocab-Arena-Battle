import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { fakeBackend, ME } from "@/features/auth/testing";
import RoomsApp from "./RoomsApp";

// Next keeps one router object across renders; the mock must too.
const { push, router } = vi.hoisted(() => {
  const push = vi.fn();
  return { push, router: { push, replace: push } };
});
vi.mock("next/navigation", () => ({ useRouter: () => router }));

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  push.mockReset();
});

const HOST = { nickname: "Bé Na", avatarKey: "avatar-3", ready: false };
const ROOM = {
  code: "ABC234",
  state: "OPEN",
  you: "HOST",
  host: HOST,
  guest: null,
  topic: "animals",
  level: "A1",
  direction: "VI_TO_EN",
  bothReady: false,
};
const OPTIONS = [{ topic: "animals", level: "A1", wordCount: 20 }];

describe("Private rooms", () => {
  it("creates a room and shows the guest once they join", async () => {
    let current: [number, unknown] = [404, { error: "NOT_FOUND" }];
    const calls = fakeBackend({
      "GET /api/v1/me": () => [200, ME],
      "GET /api/v1/practice/options": () => [200, OPTIONS],
      "GET /api/v1/rooms/current": () => current,
      "POST /api/v1/rooms": () => [201, ROOM],
    });
    render(<RoomsApp />);

    fireEvent.click(await screen.findByRole("radio", { name: "Việt → Anh" }));
    fireEvent.click(screen.getByRole("button", { name: "Tạo phòng" }));

    expect(await screen.findByRole("heading", { name: "Phòng ABC234" })).toBeTruthy();
    const post = calls.find((c) => c.method === "POST" && c.url === "/api/v1/rooms")!;
    expect(post.body).toEqual({ topic: "animals", level: "A1", direction: "VI_TO_EN" });
    expect(post.headers["X-CSRF-TOKEN"]).toBe("t-1");

    current = [
      200,
      { ...ROOM, state: "FULL", guest: { nickname: "Lửa Đỏ", avatarKey: "avatar-1", ready: true } },
    ];
    expect(await screen.findByText(/Lửa Đỏ/, {}, { timeout: 3000 })).toBeTruthy();
  });

  it("explains a wrong room code", async () => {
    fakeBackend({
      "GET /api/v1/me": () => [200, ME],
      "GET /api/v1/practice/options": () => [200, OPTIONS],
      "GET /api/v1/rooms/current": () => [404],
      "POST /api/v1/rooms/join": () => [404, { error: "NOT_FOUND" }],
    });
    render(<RoomsApp />);

    fireEvent.change(await screen.findByLabelText("Mã phòng"), { target: { value: "zzzzzz" } });
    fireEvent.click(screen.getByRole("button", { name: "Vào phòng" }));

    expect((await screen.findByRole("alert")).textContent).toMatch("Không tìm thấy phòng");
  });

  it("sends players without a nickname to the profile page", async () => {
    fakeBackend({ "GET /api/v1/me": () => [200, { ...ME, needsProfile: true }] });
    render(<RoomsApp />);

    await vi.waitFor(() => expect(push).toHaveBeenCalledWith("/profile"));
  });
});
